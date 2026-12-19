package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.ui.theme.spaceBackground

/**
 * Артында жұлдызды аспан тұрған Scaffold. Барлық экран осыны қолданады.
 * [backdrop] – аспанның үстіндегі, бірақ мазмұнның астындағы сурет.
 */
@Composable
fun SpaceScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    backdrop: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(modifier = modifier.spaceBackground()) {
        backdrop()
        Scaffold(
            topBar = topBar,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}

/**
 * Үлкен тақырыбы бар экран, iPhone-дағыдай: тізімді айналдырғанда тақырып кішірейеді.
 * Төменгі мәзірдегі үш экран осыны қолданады.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LargeTitleScaffold(
    title: String,
    navigationAction: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    SpaceScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = navigationAction,
                actions = actions,
                expandedHeight = 128.dp,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    actionIconContentColor = MaterialTheme.colorScheme.primary,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        content = content,
    )
}

/** Ішкі экранның жоғарғы жолағы: сол жақта әрекет, ортасында шағын тақырып. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InlineTopBar(
    title: String,
    navigationAction: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    actionColor: Color = MaterialTheme.colorScheme.primary,
) {
    CenterAlignedTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = navigationAction,
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            actionIconContentColor = actionColor,
        ),
    )
}

/** iPhone-дағыдай артқа батырмасы: көрсеткі және алдыңғы экранның атауы. */
@Composable
fun BackButton(
    previousTitle: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(start = 4.dp, end = 8.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Text(previousTitle, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
    }
}

/** Жоғарғы жолақтағы мәтіндік батырма: «Өңдеу», «Сақтау»... */
@Composable
fun BarTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isBold: Boolean = false,
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(
            text = text,
            style = if (isBold) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyLarge
            },
            maxLines = 1,
        )
    }
}

@Composable
fun BarIconButton(
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            tint = LocalContentColor.current,
        )
    }
}
