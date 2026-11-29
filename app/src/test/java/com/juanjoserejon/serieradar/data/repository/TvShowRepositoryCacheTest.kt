package com.juanjoserejon.serieradar.data.repository

import com.juanjoserejon.serieradar.data.local.FakeSearchCacheDataSource
import com.juanjoserejon.serieradar.data.local.SearchCacheEntry
import com.juanjoserejon.serieradar.data.remote.RemoteResult
import com.juanjoserejon.serieradar.data.remote.TvShowDataSource
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowSummaryDto
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TvShowRepositoryCacheTest {
    private val remote = mockk<TvShowDataSource>()
    private val cache = FakeSearchCacheDataSource()
    private var currentTime = Instant.parse("2026-11-29T08:00:00Z")
    private val repository = TvShowRepositoryImpl(
        remote = remote,
        cache = cache,
        clock = object : Clock {
            override fun now(): Instant = currentTime
        },
    )
    private val office = TvShowSummary(id = 526, name = "The Office", premiereYear = 2005)
    private val officeMatch = TvmazeSearchResultDto(
        tvShow = TvmazeShowSummaryDto(id = 526, name = "The Office", premiered = "2005-03-24"),
    )
    private val invalidMatch = officeMatch.copy(
        tvShow = officeMatch.tvShow.copy(
            id = 0,
        ),
    )

    @Test
    fun `GIVEN an entry younger than the TTL WHEN searching THEN it returns it without a request`() = runTest {
        // Given
        val entry = SearchCacheEntry(
            shows = listOf(office),
            updatedAtMillis = (currentTime - 3.minutes + 1.milliseconds).toEpochMilliseconds(),
        )
        cache.write("The Office", entry)

        // When
        val result = repository.searchTvShows(" \tThe Office  ")

        // Then
        assertEquals(DomainResult.Success(entry.shows), result)
        coVerify(exactly = 0) { remote.searchTvShows(any()) }
    }

    @Test
    fun `GIVEN no cache entry WHEN TVmaze returns mixed matches THEN it stores the valid results at the time of success`() = runTest {
        // Given
        val query = "The Office"
        val secondMatch = TvmazeSearchResultDto(
            tvShow = TvmazeShowSummaryDto(id = 1292, name = "The Office", premiered = "2001-07-09"),
        )
        val expected = listOf(
            office,
            office.copy(
                id = 1292,
                premiereYear = 2001,
            ),
        )
        coEvery { remote.searchTvShows(query) } coAnswers {
            currentTime += 1.seconds
            RemoteResult.Success(listOf(officeMatch, invalidMatch, secondMatch))
        }

        // When
        val result = repository.searchTvShows("  $query  ")

        // Then
        assertEquals(DomainResult.Success(expected), result)
        assertEquals(SearchCacheEntry(expected, currentTime.toEpochMilliseconds()), cache.read(query))
    }

    @Test
    fun `GIVEN an expired entry WHEN TVmaze returns only invalid matches THEN it returns an error without renewing the cache`() = runTest {
        // Given
        val query = "The Office"
        val expired = SearchCacheEntry(listOf(office), (currentTime - 3.minutes).toEpochMilliseconds())
        cache.write(query, expired)
        coEvery { remote.searchTvShows(query) } returns RemoteResult.Success(listOf(invalidMatch))

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Failure(DomainError.InvalidResponse), result)
        assertEquals(expired, cache.read(query))
    }

    @Test
    fun `GIVEN an empty network result WHEN repeating the query THEN it reuses the cached empty list`() = runTest {
        // Given
        val query = "Unknown title"
        coEvery { remote.searchTvShows(query) } returns RemoteResult.Success(emptyList())

        // When
        val first = repository.searchTvShows(query)
        val second = repository.searchTvShows(" $query ")

        // Then
        val expected = DomainResult.Success(emptyList<TvShowSummary>())
        assertEquals(expected, first)
        assertEquals(expected, second)
        assertEquals(SearchCacheEntry(emptyList(), currentTime.toEpochMilliseconds()), cache.read(query))
        coVerify(exactly = 1) { remote.searchTvShows(query) }
    }

    @Test
    fun `GIVEN an entry exactly as old as the TTL WHEN searching THEN it refreshes the entry`() = runTest {
        // Given
        val query = "The Office"
        cache.write(query, SearchCacheEntry(emptyList(), (currentTime - 3.minutes).toEpochMilliseconds()))
        coEvery { remote.searchTvShows(query) } returns RemoteResult.Success(listOf(officeMatch))

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Success(listOf(office)), result)
        assertEquals(SearchCacheEntry(listOf(office), currentTime.toEpochMilliseconds()), cache.read(query))
        coVerify(exactly = 1) { remote.searchTvShows(query) }
    }

    @Test
    fun `GIVEN queries with different case and accents WHEN searching THEN their entries stay separate`() = runTest {
        // Given
        val expected = mapOf(
            "Café" to listOf(office),
            "café" to emptyList(),
            "cafe" to listOf(
                office.copy(
                    id = 1292,
                    premiereYear = 2001,
                ),
            ),
        )
        expected.forEach { (query, shows) ->
            cache.write(query, SearchCacheEntry(shows, currentTime.toEpochMilliseconds()))
        }

        // When
        val results = expected.keys.associateWith { query -> repository.searchTvShows("  $query  ") }

        // Then
        assertEquals(expected.mapValues { DomainResult.Success(it.value) }, results)
        coVerify(exactly = 0) { remote.searchTvShows(any()) }
    }

    @Test
    fun `GIVEN an expired entry WHEN the refresh fails THEN it returns the failure and keeps the entry`() = runTest {
        // Given
        val query = "The Office"
        val expired = SearchCacheEntry(listOf(office), (currentTime - 3.minutes).toEpochMilliseconds())
        cache.write(query, expired)
        coEvery { remote.searchTvShows(query) } returns RemoteResult.ConnectionFailure

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Failure(DomainError.NoConnection), result)
        assertEquals(expired, cache.read(query))
    }

    @Test
    fun `GIVEN a remote refresh returns after cancellation WHEN searching THEN it does not renew the cache`() = runTest {
        // Given
        val query = "The Office"
        val expired = SearchCacheEntry(emptyList(), (currentTime - 3.minutes).toEpochMilliseconds())
        cache.write(query, expired)
        coEvery { remote.searchTvShows(query) } coAnswers {
            currentCoroutineContext().cancel()
            RemoteResult.Success(listOf(officeMatch))
        }

        // When
        val search = async { repository.searchTvShows(query) }

        // Then
        assertFailsWith<CancellationException> { search.await() }
        assertEquals(expired, cache.read(query))
    }

    @Test
    fun `GIVEN TVmaze is rate limited WHEN searching a fresh cached query THEN the cache is still available`() = runTest {
        // Given
        val query = "The Office"
        val limitedQuery = "Severance"
        cache.write(query, SearchCacheEntry(listOf(office), currentTime.toEpochMilliseconds()))
        coEvery { remote.searchTvShows(limitedQuery) } returns RemoteResult.RateLimited(5.seconds)

        // When
        val limited = repository.searchTvShows(limitedQuery)
        val cached = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Failure(DomainError.RateLimited(5.seconds)), limited)
        assertEquals(DomainResult.Success(listOf(office)), cached)
        coVerify(exactly = 0) { remote.searchTvShows(query) }
    }
}
