package com.juanjoserejon.serieradar.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juanjoserejon.serieradar.presentation.CollectUiEffects
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiEffect

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CollectUiEffects(viewModel.uiEffects) { effect ->
        when (effect) {
            UiEffect.NavigateBack -> {
                onNavigateBack()
            }
        }
    }

    DetailContent(
        uiState = uiState,
        modifier = modifier,
        onAction = viewModel::onAction,
    )
}
