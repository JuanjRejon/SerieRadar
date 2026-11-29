package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.presentation.AttributionLink
import com.juanjoserejon.serieradar.presentation.messageRes
import com.juanjoserejon.serieradar.presentation.search.SearchContract.Content
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiState
import com.juanjoserejon.serieradar.presentation.theme.SerieRadarTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun SearchContent(
    uiState: UiState,
    queryField: TextFieldState,
    modifier: Modifier = Modifier,
    onAction: (UiAction) -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                state = queryField,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search_series)) },
                trailingIcon = if (queryField.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { onAction(UiAction.ClearClick) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_clear),
                                contentDescription = stringResource(R.string.search_clear_query),
                            )
                        }
                    }
                } else {
                    null
                },
                lineLimits = TextFieldLineLimits.SingleLine,
            )

            when (val content = uiState.content) {
                Content.Initial -> {
                    Text(stringResource(R.string.search_initial))
                }

                Content.Loading -> {
                    val loadingLabel = stringResource(R.string.search_loading)
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = loadingLabel },
                    )
                }

                is Content.Results -> {
                    SearchResults(
                        shows = content.shows,
                        onItemClick = { id -> onAction(UiAction.ItemClick(id)) },
                    )
                }

                Content.NoResults -> {
                    Text(stringResource(R.string.search_no_results))
                }

                is Content.Error -> {
                    Text(stringResource(content.error.messageRes(R.string.search_error)))
                    Button(onClick = { onAction(UiAction.RetryClick) }) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    shows: ImmutableList<TvShowSummary>,
    onItemClick: (Int) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(
            items = shows,
            key = { it.id },
            contentType = { "show" },
        ) { show ->
            val year = show.premiereYear
            ListItem(
                modifier = Modifier.clickable(
                    onClickLabel = stringResource(R.string.search_open_detail),
                    onClick = { onItemClick(show.id) },
                ),
                supportingContent = if (year != null) {
                    { Text(year.toString()) }
                } else null,
            ) {
                Text(show.name)
            }
        }
        item(key = "tvmaze_credit", contentType = "credit") {
            AttributionLink(
                label = stringResource(R.string.tvmaze_credit),
                url = stringResource(R.string.tvmaze_home_url),
            )
        }
    }
}

internal class SearchPreviewProvider : PreviewParameterProvider<UiState> {
    private val query = "The Office"
    private val states = mapOf(
        "Initial" to UiState(),
        "Loading" to UiState(query = query, content = Content.Loading),
        "Results" to UiState(
            query = query,
            content = Content.Results(
                shows = persistentListOf(
                    TvShowSummary(id = 526, name = "The Office", premiereYear = 2005),
                    TvShowSummary(id = 1292, name = "The Office", premiereYear = 2001),
                ),
            ),
        ),
        "NoResults" to UiState(query = "zzzz", content = Content.NoResults),
        "Error" to UiState(query = query, content = Content.Error(DomainError.NoConnection)),
    )

    override val values: Sequence<UiState> = states.values.asSequence()

    override fun getDisplayName(
        index: Int,
    ): String? = states.keys.elementAtOrNull(index)
}

@Preview(group = "Search", showBackground = true)
@Composable
private fun SearchContentPreview(
    @PreviewParameter(SearchPreviewProvider::class) uiState: UiState,
) {
    SerieRadarTheme(dynamicColor = false) {
        SearchContent(
            uiState = uiState,
            queryField = rememberTextFieldState(initialText = uiState.query),
            onAction = {},
        )
    }
}
