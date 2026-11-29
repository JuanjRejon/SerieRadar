package com.juanjoserejon.serieradar.data.remote

import com.juanjoserejon.serieradar.BuildConfig
import com.juanjoserejon.serieradar.data.local.FakeSearchCacheDataSource
import com.juanjoserejon.serieradar.data.local.SearchCacheDataSource
import com.juanjoserejon.serieradar.di.appModule
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCase
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCase
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TvmazeIntegrationTest {
    private val application = koinApplication { modules(appModule) }
    private val dispatcher = Dispatcher()

    @AfterTest
    fun closeGraph() {
        application.close()
        dispatcher.executorService.shutdown()
    }

    @Test
    fun `GIVEN a TVmaze search array WHEN searching THEN it returns matches in API order`() = runTest {
        // Given
        val requests = respondWith(
            """
            [
                {"score": 0.9, "show": {"id": 2450, "name": "The Office", "premiered": null}},
                {"score": 0.8, "show": {"id": 526, "name": "The Office", "premiered": "2005-03-24", "runtime": 30}}
            ]
            """.trimIndent()
        )
        val search = application.koin.get<SearchTvShowsUseCase>()

        // When
        val result = search("  Café & Friends  ")

        // Then
        val expected = listOf(
            TvShowSummary(id = 2450, name = "The Office", premiereYear = null),
            TvShowSummary(id = 526, name = "The Office", premiereYear = 2005)
        )
        assertEquals(DomainResult.Success(expected), result)
        val request = requests.single()
        assertEquals("https", request.url.scheme)
        assertEquals("api.tvmaze.com", request.url.host)
        assertEquals("/search/shows", request.url.encodedPath)
        assertEquals("Café & Friends", request.url.queryParameter("q"))
        assertEquals("SerieRadar/${BuildConfig.VERSION_NAME}", request.header("User-Agent"))
    }

    @Test
    fun `GIVEN an empty search array WHEN searching THEN the empty list is a success`() = runTest {
        // Given
        respondWith("[]")
        val search = application.koin.get<SearchTvShowsUseCase>()

        // When
        val result = search("The Office")

        // Then
        assertEquals(DomainResult.Success(emptyList()), result)
    }

    @Test
    fun `GIVEN a detail object without an image WHEN loading it THEN the detail is available`() = runTest {
        // Given
        val requests = respondWith(
            """
            {
                "id": 526,
                "name": "The Office",
                "url": "https://www.tvmaze.com/shows/526/the-office",
                "genres": ["Comedy"],
                "language": "English",
                "premiered": "2005-03-24",
                "status": "Ended",
                "image": null,
                "summary": "<p>Ignored field</p>"
            }
            """.trimIndent()
        )
        val getDetail = application.koin.get<GetTvShowDetailUseCase>()

        // When
        val result = getDetail(526)

        // Then
        val expected = TvShowDetail(
            id = 526,
            name = "The Office",
            genres = persistentListOf("Comedy"),
            language = "English",
            premiereDate = "2005-03-24",
            status = "Ended",
            imageUrl = null,
            sourceUrl = "https://www.tvmaze.com/shows/526/the-office"
        )
        assertEquals(DomainResult.Success(expected), result)
        assertEquals("/shows/526", requests.single().url.encodedPath)
    }

    @Test
    fun `GIVEN a detail response with an unexpected shape WHEN loading it THEN it is invalid`() = runTest {
        // Given
        respondWith("[]")
        val getDetail = application.koin.get<GetTvShowDetailUseCase>()

        // When
        val result = getDetail(526)

        // Then
        assertEquals(DomainResult.Failure(DomainError.InvalidResponse), result)
    }

    @Test
    fun `GIVEN HTTP 404 WHEN loading the detail THEN the show is not found`() = runTest {
        // Given
        respondWith("""{"message":"Not Found"}""", statusCode = 404)
        val getDetail = application.koin.get<GetTvShowDetailUseCase>()

        // When
        val result = getDetail(526)

        // Then
        assertEquals(DomainResult.Failure(DomainError.NotFound), result)
    }

    @Test
    fun `GIVEN a DNS failure WHEN searching THEN the result reports no connection`() = runTest {
        // Given
        intercept { throw UnknownHostException("api.tvmaze.com") }
        val search = application.koin.get<SearchTvShowsUseCase>()

        // When
        val result = search("The Office")

        // Then
        assertEquals(DomainResult.Failure(DomainError.NoConnection), result)
    }

    private fun respondWith(
        body: String,
        statusCode: Int = 200,
    ): List<Request> {
        val requests = CopyOnWriteArrayList<Request>()
        intercept { chain ->
            val request = chain.request()
            requests.add(request)
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(statusCode)
                .message("Local response")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return requests
    }

    private fun intercept(
        interceptor: Interceptor,
    ) {
        val client = application.koin.get<OkHttpClient>().newBuilder()
            .dispatcher(dispatcher)
            .addInterceptor(interceptor)
            .build()
        application.modules(
            module {
                single { client }
                single<SearchCacheDataSource> { FakeSearchCacheDataSource() }
            },
        )
    }
}
