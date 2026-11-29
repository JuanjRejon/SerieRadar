package com.juanjoserejon.serieradar.data.remote

import com.juanjoserejon.serieradar.data.captureFailureInChild
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource

class TvShowDataSourceImplTest {
    private val api = mockk<TvmazeApi>()
    private val timeSource = TestTimeSource()
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-11-29T05:30:00Z")
    }
    private val dataSource = TvShowDataSourceImpl(
        api = api,
        clock = clock,
        rateLimiter = TvmazeRateLimiter(timeSource),
    )

    @Test
    fun `GIVEN HTTP 200 without a body WHEN requesting detail THEN it returns an invalid response`() = runTest {
        // Given
        coEvery { api.getTvShowDetail(526) } returns Response.success(null)

        // When
        val result = dataSource.getTvShowDetail(526)

        // Then
        assertEquals(RemoteResult.InvalidResponse, result)
    }

    @Test
    fun `GIVEN a serialization exception WHEN searching THEN it returns an invalid response`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } throws SerializationException("Invalid JSON")

        // When
        val result = dataSource.searchTvShows("The Office")

        // Then
        assertEquals(RemoteResult.InvalidResponse, result)
    }

    @Test
    fun `GIVEN an IO exception WHEN searching THEN it returns a connection failure`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } throws IOException("Connection lost")

        // When
        val result = dataSource.searchTvShows("The Office")

        // Then
        assertEquals(RemoteResult.ConnectionFailure, result)
    }

    @Test
    fun `GIVEN cancellation during a request WHEN deserialization fails THEN it propagates cancellation`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } coAnswers {
            currentCoroutineContext().cancel()
            throw SerializationException("Invalid JSON")
        }

        // When
        val failure = captureFailureInChild { dataSource.searchTvShows("The Office") }

        // Then
        assertIs<CancellationException>(failure)
    }

    @Test
    fun `GIVEN cancellation during a request WHEN IO fails THEN it propagates cancellation`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } coAnswers {
            currentCoroutineContext().cancel()
            throw IOException("Connection lost")
        }

        // When
        val failure = captureFailureInChild { dataSource.searchTvShows("The Office") }

        // Then
        assertIs<CancellationException>(failure)
    }

    @Test
    fun `GIVEN Retry-After in seconds WHEN TVmaze limits the request THEN it exposes the wait`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } returns rateLimitResponse("7")

        // When
        val result = dataSource.searchTvShows("The Office")

        // Then
        assertEquals(RemoteResult.RateLimited(7.seconds), result)
    }

    @Test
    fun `GIVEN Retry-After as an HTTP date WHEN TVmaze limits the request THEN it exposes the wait`() = runTest {
        // Given
        val retryAfterDate = "Sun, 29 Nov 2026 05:30:07 GMT"
        coEvery { api.searchTvShows("The Office") } returns rateLimitResponse(retryAfterDate)

        // When
        val result = dataSource.searchTvShows("The Office")

        // Then
        assertEquals(RemoteResult.RateLimited(7.seconds), result)
    }

    @Test
    fun `GIVEN a negative Retry-After WHEN TVmaze limits the request THEN it uses the fallback wait`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } returns rateLimitResponse("-5")

        // When
        val result = dataSource.searchTvShows("The Office")

        // Then
        assertEquals(RemoteResult.RateLimited(3.seconds), result)
    }

    @Test
    fun `GIVEN a Retry-After date in the past WHEN TVmaze limits the request THEN the wait is zero`() = runTest {
        // Given
        val query = "The Office"
        val retryAfterDate = "Sun, 29 Nov 2026 05:29:59 GMT"
        coEvery { api.searchTvShows(query) } returns rateLimitResponse(retryAfterDate) andThen
            Response.success(emptyList())

        // When
        val limited = dataSource.searchTvShows(query)
        val immediateRetry = dataSource.searchTvShows(query)

        // Then
        assertEquals(RemoteResult.RateLimited(Duration.ZERO), limited)
        assertEquals(RemoteResult.Success(emptyList()), immediateRetry)
        coVerify(exactly = 2) { api.searchTvShows(query) }
    }

    @Test
    fun `GIVEN Retry-After WHEN requesting search and detail THEN both avoid network until the deadline`() = runTest {
        // Given
        val query = "The Office"
        val detail = TvmazeShowDetailDto(
            id = 526,
            name = "The Office",
            url = "https://www.tvmaze.com/shows/526/the-office",
        )
        coEvery { api.searchTvShows(query) } returns rateLimitResponse("5")
        coEvery { api.getTvShowDetail(detail.id) } returns Response.success(detail)

        // When
        val initialLimit = dataSource.searchTvShows(query)
        timeSource += 4.seconds
        val blockedSearch = dataSource.searchTvShows(query)
        val blockedDetail = dataSource.getTvShowDetail(detail.id)
        timeSource += 1.seconds
        val result = dataSource.getTvShowDetail(detail.id)

        // Then
        assertEquals(RemoteResult.RateLimited(5.seconds), initialLimit)
        assertEquals(RemoteResult.RateLimited(1.seconds), blockedSearch)
        assertEquals(RemoteResult.RateLimited(1.seconds), blockedDetail)
        assertEquals(RemoteResult.Success(detail), result)
        coVerify(exactly = 1) { api.searchTvShows(query) }
        coVerify(exactly = 1) { api.getTvShowDetail(detail.id) }
    }

    @Test
    fun `GIVEN HTTP 429 without Retry-After WHEN searching again THEN it uses a short fallback wait`() = runTest {
        // Given
        val query = "The Office"
        coEvery { api.searchTvShows(query) } returns rateLimitResponse()

        // When
        val initialLimit = dataSource.searchTvShows(query)
        timeSource += 1.seconds
        val blockedSearch = dataSource.searchTvShows(query)

        // Then
        assertEquals(RemoteResult.RateLimited(3.seconds), initialLimit)
        assertEquals(RemoteResult.RateLimited(2.seconds), blockedSearch)
        coVerify(exactly = 1) { api.searchTvShows(query) }
    }

    @Test
    fun `GIVEN the API call is cancelled WHEN requesting a show THEN cancellation propagates`() = runTest {
        // Given
        val cancellation = CancellationException("Cancelled request")
        coEvery { api.getTvShowDetail(526) } throws cancellation

        // When
        val failure = assertFailsWith<CancellationException> { dataSource.getTvShowDetail(526) }

        // Then
        assertSame(cancellation, failure)
    }

    @Test
    fun `GIVEN a rate limit response arrives after cancellation WHEN searching again THEN the new request is not blocked`() = runTest {
        // Given
        coEvery { api.searchTvShows("The Office") } coAnswers {
            currentCoroutineContext().cancel()
            rateLimitResponse("7")
        }
        coEvery { api.searchTvShows("Severance") } returns Response.success(emptyList())

        // When
        val cancelledSearch = async { dataSource.searchTvShows("The Office") }
        assertFailsWith<CancellationException> { cancelledSearch.await() }
        val result = dataSource.searchTvShows("Severance")

        // Then
        assertEquals(RemoteResult.Success(emptyList()), result)
        coVerify(exactly = 1) { api.searchTvShows("Severance") }
    }

    private fun rateLimitResponse(
        retryAfter: String? = null,
    ): Response<List<TvmazeSearchResultDto>> {
        val response = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://api.tvmaze.com/search/shows").build())
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .apply {
                if (retryAfter != null) header("Retry-After", retryAfter)
            }
            .build()
        return Response.error("".toResponseBody(), response)
    }
}
