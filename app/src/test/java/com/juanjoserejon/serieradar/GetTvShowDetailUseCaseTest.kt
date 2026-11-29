package com.juanjoserejon.serieradar

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCase
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCaseImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetTvShowDetailUseCaseTest {
    private val repository = mockk<TvShowRepository>()
    private val useCase: GetTvShowDetailUseCase = GetTvShowDetailUseCaseImpl(repository)

    @Test
    fun `GIVEN an existing TV show ID WHEN loading the detail THEN it returns the TV show`() = runTest {
        // Given
        val tvShow = TvShowDetail(
            id = 526,
            name = "The Office",
            genres = listOf("Comedy"),
            language = "English",
            premiereDate = "2005-03-24",
            status = "Ended",
            imageUrl = null,
            sourceUrl = "https://www.tvmaze.com/shows/526/the-office"
        )
        coEvery { repository.getTvShowDetail(tvShow.id) } returns DomainResult.Success(tvShow)

        // When
        val result = useCase(tvShow.id)

        // Then
        assertEquals(DomainResult.Success(tvShow), result)
    }

    @Test
    fun `GIVEN a missing TV show WHEN loading the detail THEN it returns not found`() = runTest {
        // Given
        val id = 526
        val expected = DomainResult.Failure(DomainError.NotFound)
        coEvery { repository.getTvShowDetail(id) } returns expected

        // When
        val result = useCase(id)

        // Then
        assertEquals(expected, result)
    }

    @Test
    fun `GIVEN a non-positive ID WHEN loading the detail THEN it fails without a lookup`() = runTest {
        // Given
        val id = 0

        // When
        val result = useCase(id)

        // Then
        assertEquals(DomainResult.Failure(DomainError.InvalidTvShowId), result)
        coVerify(exactly = 0) { repository.getTvShowDetail(any()) }
    }
}
