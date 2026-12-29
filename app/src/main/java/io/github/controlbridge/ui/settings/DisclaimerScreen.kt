/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets

@Composable
fun DisclaimerScreen(
    navigateBack: (() -> Unit)? = null
) {
    val colors = WireTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = stringResource(R.string.game_ban_warning_section_title),
            subtitle = "Important Notice",
            onBack = navigateBack,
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
                        .background(colors.danger.copy(alpha = 0.06f), WireShape)
                        .border(1.dp, colors.danger, WireShape)
                        .cornerBrackets(color = colors.danger, length = 12.dp, strokeWidth = 2.dp)
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WireIcon(
                            painter = painterResource(R.drawable.ic_warning),
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        WireText(
                            text = "[!] ${stringResource(R.string.game_ban_warning_title).uppercase()}",
                            style = WireTheme.type.titleMedium,
                            color = colors.danger,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    WireDivider(color = colors.danger.copy(alpha = 0.35f))
                    Spacer(Modifier.height(14.dp))

                    WireText(
                        text = stringResource(R.string.game_ban_warning_message),
                        style = WireTheme.type.body,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}
