package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val queryField = rememberTextFieldState(initialText = uiState.query)

    LaunchedEffect(queryField, viewModel) {
        snapshotFlow { queryField.text.toString() }.collect { query ->
            viewModel.onAction(UiAction.QueryChange(query))
        }
    }

    SearchContent(
        uiState = uiState,
        queryField = queryField,
        modifier = modifier,
        onAction = viewModel::onAction,
    )
}
