package com.juanjoserejon.serieradar.presentation.detail

import androidx.compose.runtime.Immutable
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowDetail

object DetailContract {
    @Immutable
    sealed interface UiState {
        data object Loading : UiState
        data object NotFound : UiState

        data class Loaded(
            val show: TvShowDetail,
        ) : UiState

        data class Error(
            val error: DomainError.Recoverable,
        ) : UiState
    }

    sealed interface UiAction {
        data object BackClick : UiAction
        data object RetryClick : UiAction
    }

    sealed interface UiEffect {
        data object NavigateBack : UiEffect
    }
}
