package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.runtime.Immutable
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import kotlinx.collections.immutable.ImmutableList

object SearchContract {
    @Immutable
    data class UiState(
        val query: String = "",
        val content: Content = Content.Initial,
    )

    sealed interface Content {
        data object Initial : Content
        data object Loading : Content
        data object NoResults : Content

        data class Results(
            val shows: ImmutableList<TvShowSummary>,
        ) : Content

        data class Error(
            val error: DomainError.Recoverable,
        ) : Content
    }

    sealed interface UiAction {
        data class QueryChange(
            val query: String,
        ) : UiAction

        data object ClearClick : UiAction
        data object RetryClick : UiAction

        data class ItemClick(
            val tvShowId: Int,
        ) : UiAction
    }

    sealed interface UiEffect {
        data class NavigateToDetail(
            val tvShowId: Int,
        ) : UiEffect
    }
}
