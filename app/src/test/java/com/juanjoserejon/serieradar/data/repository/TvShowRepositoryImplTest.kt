package com.juanjoserejon.serieradar.data.repository

import com.juanjoserejon.serieradar.data.local.FakeSearchCacheDataSource
import com.juanjoserejon.serieradar.data.remote.RemoteResult
import com.juanjoserejon.serieradar.data.remote.TvShowDataSource
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeImageDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

class TvShowRepositoryImplTest {
    private val remote = mockk<TvShowDataSource>()
    private val repository = TvShowRepositoryImpl(
        remote = remote,
        cache = FakeSearchCacheDataSource(),
        clock = object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(0)
        },
    )
    private val detail = TvmazeShowDetailDto(
        id = 526,
        name = "The Office",
        url = "https://www.tvmaze.com/shows/526/the-office"
    )

    @Test
    fun `GIVEN a blank query WHEN searching THEN it returns an empty success without a request`() = runTest {
        // Given
        val query = " \t "

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Success(emptyList<TvShowSummary>()), result)
        coVerify(exactly = 0) { remote.searchTvShows(any()) }
    }

    @Test
    fun `GIVEN HTTP 404 WHEN searching THEN it returns service unavailable`() = runTest {
        // Given
        val query = "The Office"
        coEvery { remote.searchTvShows(query) } returns RemoteResult.HttpFailure(404)

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Failure(DomainError.ServiceUnavailable), result)
    }

    @Test
    fun `GIVEN HTTP 500 WHEN searching THEN it returns service unavailable`() = runTest {
        // Given
        val query = "The Office"
        coEvery { remote.searchTvShows(query) } returns RemoteResult.HttpFailure(500)

        // When
        val result = repository.searchTvShows(query)

        // Then
        assertEquals(DomainResult.Failure(DomainError.ServiceUnavailable), result)
    }

    @Test
    fun `GIVEN detail for a different show ID WHEN loading detail THEN it returns an invalid response`() = runTest {
        // Given
        val unexpectedDetail = detail.copy(
            id = detail.id + 1,
        )
        coEvery { remote.getTvShowDetail(detail.id) } returns RemoteResult.Success(unexpectedDetail)

        // When
        val result = repository.getTvShowDetail(detail.id)

        // Then
        assertEquals(DomainResult.Failure(DomainError.InvalidResponse), result)
    }

    @Test
    fun `GIVEN no HTTPS original poster WHEN loading detail THEN it uses the HTTPS medium poster`() = runTest {
        // Given
        val medium = "https://static.tvmaze.com/poster-medium.jpg"
        val image = TvmazeImageDto(original = "http://static.tvmaze.com/poster.jpg", medium = medium)
        coEvery { remote.getTvShowDetail(detail.id) } returns RemoteResult.Success(
            detail.copy(
                image = image,
            ),
        )

        // When
        val result = repository.getTvShowDetail(detail.id)

        // Then
        val loadedDetail = assertIs<DomainResult.Success<TvShowDetail>>(result).value
        assertEquals(medium, loadedDetail.imageUrl)
    }

    @Test
    fun `GIVEN mutable API genres WHEN loading detail THEN it returns an immutable snapshot`() = runTest {
        // Given
        val genres = mutableListOf("Comedy")
        coEvery { remote.getTvShowDetail(detail.id) } returns RemoteResult.Success(
            detail.copy(
                genres = genres,
            ),
        )

        // When
        val result = repository.getTvShowDetail(detail.id)
        genres.clear()

        // Then
        val loadedDetail = assertIs<DomainResult.Success<TvShowDetail>>(result).value
        assertEquals(listOf("Comedy"), loadedDetail.genres)
    }
}
