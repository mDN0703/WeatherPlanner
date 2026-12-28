package com.example.weathertripplanner.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

private const val MIN_SCALE = 0.7f
private const val SCALE_STEP = 0.05f

/**
 * Бір жолдық жазу. Тар экранда сөз екіге бөлінбейді: оның орнына әріптер аздап кішірейеді.
 */
@Composable
fun OneLineText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(fontSize = style.fontSize * scale),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && scale > MIN_SCALE) scale -= SCALE_STEP
        },
    )
}
