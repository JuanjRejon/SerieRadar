package com.juanjoserejon.serieradar.presentation.detail

import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCase
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiAction
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiEffect
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val getTvShowDetail = mockk<GetTvShowDetailUseCase>()
    private val show = TvShowDetail(
        id = 526,
        name = "The Office",
        genres = persistentListOf("Comedy"),
        language = "English",
        premiereDate = "2005-03-24",
        status = "Ended",
        imageUrl = null,
        sourceUrl = "https://www.tvmaze.com/shows/526/the-office",
    )
    private lateinit var viewModel: DetailViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        if (::viewModel.isInitialized) {
            viewModel.viewModelScope.cancel()
        }
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a show ID WHEN the view model is created THEN it loads the detail once`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Success(show)

        // When
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        val initialState = viewModel.uiState.value
        advanceUntilIdle()

        // Then
        assertEquals(UiState.Loading, initialState)
        assertEquals(UiState.Loaded(show), viewModel.uiState.value)
        coVerify(exactly = 1) { getTvShowDetail(show.id) }
    }

    @Test
    fun `GIVEN a missing show WHEN loading the detail THEN it shows not found`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Failure(DomainError.NotFound)

        // When
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        advanceUntilIdle()

        // Then
        assertEquals(UiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN an invalid show ID WHEN loading the detail THEN it shows not found`() = runTest(dispatcher) {
        // Given
        val invalidId = 0
        coEvery { getTvShowDetail(invalidId) } returns DomainResult.Failure(DomainError.InvalidTvShowId)

        // When
        viewModel = DetailViewModel(invalidId, getTvShowDetail)
        advanceUntilIdle()

        // Then
        assertEquals(UiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a missing show WHEN pressing retry THEN it keeps the not found state without loading again`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Failure(DomainError.NotFound)
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.RetryClick)
        advanceUntilIdle()

        // Then
        assertEquals(UiState.NotFound, viewModel.uiState.value)
        coVerify(exactly = 1) { getTvShowDetail(show.id) }
    }

    @Test
    fun `GIVEN a loaded detail WHEN pressing retry THEN it keeps the detail without loading again`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Success(show)
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.RetryClick)
        advanceUntilIdle()

        // Then
        assertEquals(UiState.Loaded(show), viewModel.uiState.value)
        coVerify(exactly = 1) { getTvShowDetail(show.id) }
    }

    @Test
    fun `GIVEN a recoverable detail error WHEN retrying THEN it reloads the same show ID`() = runTest(dispatcher) {
        // Given
        val failure = DomainResult.Failure(DomainError.NoConnection)
        coEvery { getTvShowDetail(show.id) } returns failure andThen DomainResult.Success(show)
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        advanceUntilIdle()
        assertEquals(UiState.Error(DomainError.NoConnection), viewModel.uiState.value)

        // When
        viewModel.onAction(UiAction.RetryClick)
        val retryingState = viewModel.uiState.value
        viewModel.onAction(UiAction.RetryClick)
        advanceUntilIdle()

        // Then
        assertEquals(UiState.Loading, retryingState)
        assertEquals(UiState.Loaded(show), viewModel.uiState.value)
        coVerify(exactly = 2) { getTvShowDetail(show.id) }
    }

    @Test
    fun `GIVEN a detail entry WHEN pressing back THEN it emits a navigation effect`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Success(show)
        viewModel = DetailViewModel(show.id, getTvShowDetail)

        viewModel.uiEffects.test {
            // When
            viewModel.onAction(UiAction.BackClick)

            // Then
            assertEquals(UiEffect.NavigateBack, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN repeated back actions without a collector WHEN collection starts THEN only one navigation is pending`() = runTest(dispatcher) {
        // Given
        coEvery { getTvShowDetail(show.id) } returns DomainResult.Success(show)
        viewModel = DetailViewModel(show.id, getTvShowDetail)
        viewModel.onAction(UiAction.BackClick)
        viewModel.onAction(UiAction.BackClick)

        // When
        viewModel.uiEffects.test {
            val effect = awaitItem()

            // Then
            assertEquals(UiEffect.NavigateBack, effect)
            expectNoEvents()
        }
    }
}
