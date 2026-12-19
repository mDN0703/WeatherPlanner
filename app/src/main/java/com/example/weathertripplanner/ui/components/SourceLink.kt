package com.example.weathertripplanner.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

/** Дереккөзге сілтеме. Open-Meteo да, NASA да өздерін дереккөз ретінде көрсетуді сұрайды. */
@Composable
fun SourceLink(text: String, url: String, modifier: Modifier = Modifier) {
    val link = LinkAnnotation.Url(
        url = url,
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
