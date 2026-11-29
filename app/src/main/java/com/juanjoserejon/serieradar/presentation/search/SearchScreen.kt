package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.presentation.theme.SerieRadarTheme

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
) {
    val query = rememberTextFieldState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        }
    ) { innerPadding ->
        OutlinedTextField(
            state = query,
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            label = { Text(stringResource(R.string.search_series)) },
            lineLimits = TextFieldLineLimits.SingleLine
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenPreview() {
    SerieRadarTheme {
        SearchScreen()
    }
}
