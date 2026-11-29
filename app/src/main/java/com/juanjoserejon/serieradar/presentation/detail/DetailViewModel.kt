package com.juanjoserejon.serieradar.presentation.detail

import androidx.annotation.MainThread
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCase
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiAction
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiEffect
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam

class DetailViewModel(
    @InjectedParam private val tvShowId: Int,
    private val getTvShowDetail: GetTvShowDetailUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val effectChannel = Channel<UiEffect>(capacity = 1)
    val uiEffects: Flow<UiEffect> = effectChannel.receiveAsFlow()

    init {
        loadDetail()
    }

    @MainThread
    fun onAction(
        action: UiAction,
    ) {
        when (action) {
            UiAction.BackClick -> {
                effectChannel.trySend(UiEffect.NavigateBack)
            }

            UiAction.RetryClick -> {
                if (_uiState.value is UiState.Error) {
                    loadDetail()
                }
            }
        }
    }

    override fun onCleared() {
        effectChannel.cancel()
    }

    private fun loadDetail() {
        _uiState.update { UiState.Loading }
        viewModelScope.launch {
            val nextState = when (val result = getTvShowDetail(tvShowId)) {
                is DomainResult.Success -> {
                    UiState.Loaded(result.value)
                }

                is DomainResult.Failure -> {
                    when (val error = result.error) {
                        DomainError.NotFound, DomainError.InvalidTvShowId -> {
                            UiState.NotFound
                        }

                        is DomainError.Recoverable -> {
                            UiState.Error(error)
                        }
                    }
                }
            }
            _uiState.update { nextState }
        }
    }
}
