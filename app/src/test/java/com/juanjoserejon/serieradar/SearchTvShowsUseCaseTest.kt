package com.juanjoserejon.serieradar

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCase
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchTvShowsUseCaseTest {
    private val repository = mockk<TvShowRepository>()
    private val useCase: SearchTvShowsUseCase = SearchTvShowsUseCaseImpl(repository)

    @Test
    fun `GIVEN a matching query WHEN searching TV shows THEN it returns the ordered matches`() = runTest {
        // Given
        val query = "  The Office  "
        val matches = listOf(
            TvShowSummary(id = 526, name = "The Office", premiereYear = 2005),
            TvShowSummary(id = 2450, name = "The Office", premiereYear = 2001)
        )
        coEvery { repository.searchTvShows(query) } returns DomainResult.Success(matches)

        // When
        val result = useCase(query)

        // Then
        assertEquals(DomainResult.Success(matches), result)
    }

    @Test
    fun `GIVEN no matches WHEN searching TV shows THEN it returns an empty success`() = runTest {
        // Given
        val query = "Unknown show"
        val expected = DomainResult.Success(emptyList<TvShowSummary>())
        coEvery { repository.searchTvShows(query) } returns expected

        // When
        val result = useCase(query)

        // Then
        assertEquals(expected, result)
    }

    @Test
    fun `GIVEN no connection WHEN searching TV shows THEN it returns that failure`() = runTest {
        // Given
        val query = "The Office"
        val expected = DomainResult.Failure(DomainError.NoConnection)
        coEvery { repository.searchTvShows(query) } returns expected

        // When
        val result = useCase(query)

        // Then
        assertEquals(expected, result)
    }

    @Test
    fun `GIVEN a blank query WHEN searching THEN it returns an empty success without a lookup`() = runTest {
        // Given
        val query = " \t\n "

        // When
        val result = useCase(query)

        // Then
        assertEquals(DomainResult.Success(emptyList()), result)
        coVerify(exactly = 0) { repository.searchTvShows(any()) }
    }
}
