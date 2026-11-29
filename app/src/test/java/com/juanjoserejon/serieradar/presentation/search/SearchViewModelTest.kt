package com.juanjoserejon.serieradar.presentation.search

import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCase
import com.juanjoserejon.serieradar.presentation.search.SearchContract.Content
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiEffect
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val searchTvShows = mockk<SearchTvShowsUseCase>()
    private val office = TvShowSummary(id = 526, name = "The Office", premiereYear = 2005)
    private lateinit var viewModel: SearchViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = SearchViewModel(searchTvShows)
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN matches for a query WHEN the debounce expires THEN results keep their order`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val matches = persistentListOf(
            office,
            office.copy(
                id = 1292,
                premiereYear = 2001,
            ),
        )
        coEvery { searchTvShows(query) } returns DomainResult.Success(matches)

        // When
        viewModel.onAction(UiAction.QueryChange(query))
        val immediateState = viewModel.uiState.value
        advanceTimeBy(299)
        runCurrent()
        val debouncingState = viewModel.uiState.value
        advanceTimeBy(1)
        runCurrent()

        // Then
        assertEquals(UiState(query, Content.Loading), immediateState)
        assertEquals(UiState(query, Content.Loading), debouncingState)
        assertEquals(UiState(query, Content.Results(matches)), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN mutable matches WHEN the source changes them THEN the published results stay the same`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val matches = mutableListOf(office)
        coEvery { searchTvShows(query) } returns DomainResult.Success(matches)
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // When
        matches.clear()

        // Then
        assertEquals(UiState(query, Content.Results(persistentListOf(office))), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN no matches for a query WHEN search completes THEN it shows no results`() = runTest(dispatcher) {
        // Given
        val query = "Unknown show"
        coEvery { searchTvShows(query) } returns DomainResult.Success(emptyList())

        // When
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // Then
        assertEquals(UiState(query, Content.NoResults), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN an unexpected not found error WHEN searching THEN it shows a recoverable invalid response`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        coEvery { searchTvShows(query) } returns DomainResult.Failure(DomainError.NotFound)

        // When
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // Then
        assertEquals(UiState(query, Content.Error(DomainError.InvalidResponse)), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a failed search WHEN retrying THEN it searches again without a debounce`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val matches = persistentListOf(office)
        val failure = DomainResult.Failure(DomainError.NoConnection)
        coEvery { searchTvShows(query) } returns failure andThen DomainResult.Success(matches)
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()
        assertEquals(UiState(query, Content.Error(DomainError.NoConnection)), viewModel.uiState.value)

        // When
        viewModel.onAction(UiAction.RetryClick)
        val retryingState = viewModel.uiState.value
        runCurrent()

        // Then
        assertEquals(UiState(query, Content.Loading), retryingState)
        assertEquals(UiState(query, Content.Results(matches)), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN visible results WHEN the query changes THEN loading replaces them immediately`() = runTest(dispatcher) {
        // Given
        val firstQuery = "The Office"
        val nextQuery = "Severance"
        coEvery { searchTvShows(firstQuery) } returns DomainResult.Success(listOf(office))
        coEvery { searchTvShows(nextQuery) } returns DomainResult.Success(emptyList())
        viewModel.onAction(UiAction.QueryChange(firstQuery))
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.QueryChange(nextQuery))

        // Then
        assertEquals(UiState(nextQuery, Content.Loading), viewModel.uiState.value)
        coVerify(exactly = 0) { searchTvShows(nextQuery) }
    }

    @Test
    fun `GIVEN a suspended search WHEN the query changes THEN it cancels before the next debounce`() = runTest(dispatcher) {
        // Given
        val firstQuery = "The Office"
        val nextQuery = "Severance"
        val matches = persistentListOf(TvShowSummary(id = 38333, name = "Severance", premiereYear = 2022))
        val cancelled = CompletableDeferred<Unit>()
        coEvery { searchTvShows(firstQuery) } coAnswers {
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
        coEvery { searchTvShows(nextQuery) } returns DomainResult.Success(matches)
        viewModel.onAction(UiAction.QueryChange(firstQuery))
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.QueryChange(nextQuery))
        runCurrent()
        val cancelledDuringDebounce = cancelled.isCompleted
        val stateDuringDebounce = viewModel.uiState.value
        advanceUntilIdle()

        // Then
        assertTrue(cancelledDuringDebounce)
        assertEquals(UiState(nextQuery, Content.Loading), stateDuringDebounce)
        assertEquals(UiState(nextQuery, Content.Results(matches)), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN an old request for the same query WHEN it completes late THEN it cannot replace the latest results`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val matches = persistentListOf(office)
        val staleResult = CompletableDeferred<DomainResult<List<TvShowSummary>>>()
        coEvery { searchTvShows(query) } coAnswers {
            withContext(NonCancellable) { staleResult.await() }
        } andThen DomainResult.Success(matches)
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.QueryChange("Severance"))
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()
        val latestState = viewModel.uiState.value
        staleResult.complete(DomainResult.Failure(DomainError.InvalidResponse))
        runCurrent()

        // Then
        assertEquals(UiState(query, Content.Results(matches)), latestState)
        assertEquals(latestState, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a suspended search WHEN entering a blank query THEN it cancels and returns to the initial state`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val blankQuery = "  "
        val cancelled = CompletableDeferred<Unit>()
        coEvery { searchTvShows(query) } coAnswers {
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.QueryChange(blankQuery))
        val immediateState = viewModel.uiState.value
        advanceUntilIdle()

        // Then
        assertEquals(UiState(query = blankQuery), immediateState)
        assertEquals(immediateState, viewModel.uiState.value)
        assertTrue(cancelled.isCompleted)
        coVerify(exactly = 1) { searchTvShows(any()) }
    }

    @Test
    fun `GIVEN a suspended search WHEN clearing the query THEN it resets immediately and cancels the request`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val cancelled = CompletableDeferred<Unit>()
        coEvery { searchTvShows(query) } coAnswers {
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        // When
        viewModel.onAction(UiAction.ClearClick)
        val immediateState = viewModel.uiState.value
        runCurrent()

        // Then
        assertEquals(UiState(), immediateState)
        assertEquals(immediateState, viewModel.uiState.value)
        assertTrue(cancelled.isCompleted)
        coVerify(exactly = 1) { searchTvShows(any()) }
    }

    @Test
    fun `GIVEN results with the same title WHEN selecting a result THEN it navigates with its ID`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val selected = office.copy(
            id = 1292,
            premiereYear = 2001,
        )
        val shows = persistentListOf(office, selected)
        coEvery { searchTvShows(query) } returns DomainResult.Success(shows)
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()

        viewModel.uiEffects.test {
            // When
            viewModel.onAction(UiAction.ItemClick(selected.id))

            // Then
            assertEquals(UiEffect.NavigateToDetail(selected.id), awaitItem())
            assertEquals(UiState(query, Content.Results(shows)), viewModel.uiState.value)
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a selection before collecting WHEN a collector starts THEN it receives the navigation once`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        coEvery { searchTvShows(query) } returns DomainResult.Success(listOf(office))
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()
        viewModel.onAction(UiAction.ItemClick(office.id))

        // When
        viewModel.uiEffects.test {
            val effect = awaitItem()

            // Then
            assertEquals(UiEffect.NavigateToDetail(office.id), effect)
        }
        viewModel.uiEffects.test {
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a new query replaced the results WHEN selecting an old result THEN it does not navigate`() = runTest(dispatcher) {
        // Given
        val query = "The Office"
        val newQuery = "Severance"
        coEvery { searchTvShows(query) } returns DomainResult.Success(listOf(office))
        coEvery { searchTvShows(newQuery) } returns DomainResult.Success(emptyList())
        viewModel.onAction(UiAction.QueryChange(query))
        advanceUntilIdle()
        viewModel.onAction(UiAction.QueryChange(newQuery))

        viewModel.uiEffects.test {
            // When
            viewModel.onAction(UiAction.ItemClick(office.id))

            // Then
            expectNoEvents()
        }
    }
}
