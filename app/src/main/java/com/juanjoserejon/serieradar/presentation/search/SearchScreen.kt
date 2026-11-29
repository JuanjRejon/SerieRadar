package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juanjoserejon.serieradar.presentation.CollectUiEffects
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiEffect

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onItemClick: (Int) -> Unit,
    onNavigateToDetail: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val queryField = rememberTextFieldState(initialText = uiState.query)

    LaunchedEffect(queryField, viewModel) {
        snapshotFlow { queryField.text.toString() }.collect { query ->
            viewModel.onAction(UiAction.QueryChange(query))
        }
    }

    CollectUiEffects(viewModel.uiEffects) { effect ->
        when (effect) {
            is UiEffect.NavigateToDetail -> {
                onNavigateToDetail(effect.tvShowId)
            }
        }
    }

    SearchContent(
        uiState = uiState,
        queryField = queryField,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                is UiAction.ItemClick -> {
                    onItemClick(action.tvShowId)
                }

                UiAction.ClearClick -> {
                    viewModel.onAction(action)
                    queryField.setTextAndPlaceCursorAtEnd(viewModel.uiState.value.query)
                }

                is UiAction.QueryChange, UiAction.RetryClick -> {
                    viewModel.onAction(action)
                }
            }
        },
    )
}
