package com.juanjoserejon.serieradar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.presentation.theme.SerieRadarTheme

@Composable
internal fun AttributionLink(
    label: String,
    url: String,
) {
    val style = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )
    Text(
        text = buildAnnotatedString {
            withLink(LinkAnnotation.Url(url, style)) { append(label) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun AttributionLinkPreview() {
    SerieRadarTheme(dynamicColor = false) {
        AttributionLink(
            label = stringResource(R.string.tvmaze_credit),
            url = stringResource(R.string.tvmaze_home_url),
        )
    }
}
