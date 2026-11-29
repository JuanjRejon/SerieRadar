package com.juanjoserejon.serieradar.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.presentation.AttributionLink
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiAction
import com.juanjoserejon.serieradar.presentation.detail.DetailContract.UiState
import com.juanjoserejon.serieradar.presentation.messageRes
import com.juanjoserejon.serieradar.presentation.theme.SerieRadarTheme
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun DetailContent(
    uiState: UiState,
    modifier: Modifier = Modifier,
    onAction: (UiAction) -> Unit,
) {
    val title = (uiState as? UiState.Loaded)?.show?.name ?: stringResource(R.string.detail_title)
    var titleHasOverflow by remember(title) { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { layout -> titleHasOverflow = layout.hasVisualOverflow },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(UiAction.BackClick) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.detail_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (uiState) {
                    UiState.Loading -> {
                        val loadingLabel = stringResource(R.string.detail_loading)
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = loadingLabel },
                        )
                    }

                    UiState.NotFound -> {
                        Text(stringResource(R.string.detail_not_found))
                    }

                    is UiState.Loaded -> {
                        if (titleHasOverflow) {
                            Text(
                                text = uiState.show.name,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                        TvShowDetails(show = uiState.show)
                    }

                    is UiState.Error -> {
                        Text(stringResource(uiState.error.messageRes(R.string.detail_error)))
                        Button(onClick = { onAction(UiAction.RetryClick) }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            if (uiState is UiState.Loaded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AttributionLink(
                        label = stringResource(R.string.tvmaze_credit),
                        url = uiState.show.sourceUrl,
                    )
                    AttributionLink(
                        label = stringResource(R.string.tvmaze_data_license),
                        url = stringResource(R.string.tvmaze_data_license_url),
                    )
                }
            }
        }
    }
}

@Composable
private fun TvShowDetails(
    show: TvShowDetail,
) {
    val placeholder = painterResource(R.drawable.tv_show_poster_placeholder)
    AsyncImage(
        model = show.imageUrl,
        contentDescription = stringResource(R.string.detail_poster, show.name),
        placeholder = placeholder,
        fallback = placeholder,
        error = placeholder,
        modifier = Modifier
            .widthIn(max = 240.dp)
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(MaterialTheme.shapes.medium),
        contentScale = ContentScale.Fit,
    )

    if (show.genres.isNotEmpty()) {
        Text(stringResource(R.string.detail_genres, show.genres.joinToString()))
    }
    show.language?.let { Text(stringResource(R.string.detail_language, it)) }
    show.premiereDate?.let { Text(stringResource(R.string.detail_premiered, it)) }
    show.status?.let { Text(stringResource(R.string.detail_status, it)) }
}

internal class DetailPreviewProvider : PreviewParameterProvider<UiState> {
    private val states = mapOf(
        "Loading" to UiState.Loading,
        "Loaded" to UiState.Loaded(
            show = TvShowDetail(
                id = 526,
                name = "The Office",
                genres = persistentListOf("Comedy"),
                language = "English",
                premiereDate = "2005-03-24",
                status = "Ended",
                imageUrl = null,
                sourceUrl = "https://www.tvmaze.com/shows/526/the-office",
            ),
        ),
        "NotFound" to UiState.NotFound,
        "Error" to UiState.Error(DomainError.ServiceUnavailable),
    )

    override val values: Sequence<UiState> = states.values.asSequence()

    override fun getDisplayName(
        index: Int,
    ): String? = states.keys.elementAtOrNull(index)
}

@Preview(group = "Detail", showBackground = true)
@Composable
private fun DetailContentPreview(
    @PreviewParameter(DetailPreviewProvider::class) uiState: UiState,
) {
    SerieRadarTheme(dynamicColor = false) {
        DetailContent(uiState = uiState, onAction = {})
    }
}
