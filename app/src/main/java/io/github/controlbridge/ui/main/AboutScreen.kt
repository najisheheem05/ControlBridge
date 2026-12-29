/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.main

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.controlbridge.BuildConfig
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.ui.common.ComposePreview
import io.github.controlbridge.ui.components.WireChip
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable

@Preview
@Composable
fun AboutScreenPreview() {
    ComposePreview {
        AboutScreen()
    }
}

@Composable
fun AboutScreen(
    appName: String = stringResource(id = R.string.app_name),
    version: String = BuildConfig.VERSION_NAME,
    about: String = "Turn your phone into a PC game controller",
    githubUrl: String = "https://github.com/najisheheem05/ControlBridge",
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = WireTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = "About",
            subtitle = "System Info",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.lineStrong, WireShape)
                        .cornerBrackets(color = colors.accent, length = 12.dp, strokeWidth = 2.dp)
                        .padding(vertical = 28.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .border(1.dp, colors.line, WireShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.size(76.dp),
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    WireText(
                        text = appName.uppercase(),
                        style = WireTheme.type.display,
                        color = colors.textPrimary,
                    )

                    Spacer(Modifier.height(8.dp))

                    WireChip(
                        text = "V$version",
                        color = colors.accent,
                        filled = true,
                    )
                }
            }

            item {
                WireSectionHeader(text = "Overview")
                AboutCard(
                    title = "ControlBridge",
                    content = about
                )
            }

            item {
                WireSectionHeader(text = "Source")
                AboutLinkItem(
                    title = "GitHub",
                    subtitle = githubUrl,
                    icon = painterResource(R.drawable.ic_code),
                ) {
                    openLink(context, githubUrl)
                }
            }
        }
    }
}

@Composable
fun AboutCard(title: String, content: String) {
    val colors = WireTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .padding(16.dp),
    ) {
        WireText(
            text = title.uppercase(),
            style = WireTheme.type.titleSmall,
            color = colors.accent,
        )
        Spacer(Modifier.height(8.dp))
        WireText(
            text = content,
            style = WireTheme.type.body,
            color = colors.textSecondary,
        )
    }
}

@Composable
fun AboutLinkItem(
    title: String,
    subtitle: String,
    icon: Painter,
    onClick: () -> Unit
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WireIcon(
            painter = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = title.uppercase(),
                style = WireTheme.type.titleSmall,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            WireText(
                text = subtitle,
                style = WireTheme.type.monoSmall,
                color = colors.textSecondary,
            )
        }
        WireIcon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

fun openLink(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(intent)
}
