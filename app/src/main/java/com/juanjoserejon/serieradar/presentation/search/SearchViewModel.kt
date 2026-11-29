package com.juanjoserejon.serieradar.presentation.search

import androidx.annotation.MainThread
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCase
import com.juanjoserejon.serieradar.presentation.search.SearchContract.Content
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiEffect
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val SEARCH_DEBOUNCE = 300.milliseconds

class SearchViewModel(
    private val searchTvShows: SearchTvShowsUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val effectChannel = Channel<UiEffect>(capacity = 1)
    val uiEffects: Flow<UiEffect> = effectChannel.receiveAsFlow()

    private var searchJob: Job? = null

    @MainThread
    fun onAction(
        action: UiAction,
    ) {
        when (action) {
            is UiAction.QueryChange -> {
                if (action.query == _uiState.value.query) return
                startSearch(action.query, debounce = SEARCH_DEBOUNCE)
            }
            UiAction.ClearClick -> {
                startSearch(query = "", debounce = Duration.ZERO)
            }
            UiAction.RetryClick -> {
                val state = _uiState.value
                if (state.content !is Content.Error) return
                startSearch(state.query, debounce = Duration.ZERO)
            }
            is UiAction.ItemClick -> {
                val results = _uiState.value.content as? Content.Results ?: return
                if (results.shows.any { it.id == action.tvShowId }) {
                    effectChannel.trySend(UiEffect.NavigateToDetail(action.tvShowId))
                }
            }
        }
    }

    override fun onCleared() {
        effectChannel.cancel()
    }

    private fun startSearch(
        query: String,
        debounce: Duration,
    ) {
        searchJob?.cancel()
        if (query.isBlank()) {
            searchJob = null
            _uiState.update { state ->
                state.copy(
                    query = query,
                    content = Content.Initial,
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                query = query,
                content = Content.Loading,
            )
        }
        searchJob = viewModelScope.launch {
            delay(debounce)
            val result = searchTvShows(query)
            ensureActive()

            val content = when (result) {
                is DomainResult.Success -> {
                    if (result.value.isEmpty()) Content.NoResults
                    else Content.Results(result.value.toImmutableList())
                }
                is DomainResult.Failure -> {
                    val error = when (val failure = result.error) {
                        is DomainError.Recoverable -> failure
                        DomainError.NotFound, DomainError.InvalidTvShowId -> DomainError.InvalidResponse
                    }
                    Content.Error(error)
                }
            }
            _uiState.update { state ->
                state.copy(
                    content = content,
                )
            }
        }
    }
}
