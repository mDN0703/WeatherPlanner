package com.example.weathertripplanner.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.example.weathertripplanner.R

/** The license of Open-Meteo asks apps to name the source of the data and to link to it. */
@Composable
fun OpenMeteoLink(modifier: Modifier = Modifier) {
    val text = stringResource(R.string.open_meteo_attribution)
    val link = LinkAnnotation.Url(
        url = stringResource(R.string.open_meteo_url),
        styles = TextLinkStyles(
            style = SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            ),
        ),
    )
    Text(
        text = buildAnnotatedString { withLink(link) { append(text) } },
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier,
    )
}
