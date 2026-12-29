/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.main

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.ui.common.ComposePreview
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireOutlinedButton
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.viewmodel.GPEmulationViewModel

data class SetupStep(
    val title: String,
    val subtitle: String,
    val buttonText: String? = null,
    val buttonAction: (() -> Unit)? = null,
    val url: String? = null
)

@Preview
@Composable
fun SetupScreenPreview() {
    ComposePreview {
        SetupScreen()
    }
}

@Composable
fun SetupScreen(viewModel: GPEmulationViewModel? = null, navigateTo: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    val colors = WireTheme.colors
    val isTransportConnected = viewModel?.isTransportConnected?.collectAsState(false)?.value ?: false

    val steps = listOf(
        SetupStep(
            title = "Setup PC Receiver",
            subtitle = "Download ControlBridgeReceiver on your PC",
            buttonText = "Download Receiver",
            url = "https://github.com/najisheheem05/ControlBridgeReceiver/releases/latest"
        ),
        SetupStep(
            title = "Install Driver",
            subtitle = "Install ViGEm driver (required only for Windows users)",
            buttonText = "Download ViGEm",
            url = "https://github.com/nefarius/ViGEmBus/releases/latest"
        ),
        SetupStep(
            title = "Run Receiver",
            subtitle = "Launch ControlBridgeReceiver on your PC and leave it running",
            buttonText = null,
            url = null
        ),
        SetupStep(
            title = "Connect Devices",
            subtitle = "Make sure both devices are on the same Wi-Fi network",
            buttonText = "Done",
            buttonAction = {
                navigateTo?.invoke("HOME")
                GlobalConfig.INITIAL_SETUP_FINISHED.boolean = true
            },
            url = null
        )
    )

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        WireTopBar(
            title = "Setup",
            subtitle = "Step ${(currentStep + 1).toString().padStart(2, '0')} / ${steps.size.toString().padStart(2, '0')}",
        )

        // Precision step progress strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.indices.forEach { idx ->
                val active = idx <= currentStep
                val current = idx == currentStep
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            when {
                                current -> colors.accent
                                active -> colors.accentDim
                                else -> colors.background
                            },
                            WireShape,
                        )
                        .border(
                            1.dp,
                            if (active) colors.accent else colors.line,
                            WireShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    WireText(
                        text = (idx + 1).toString().padStart(2, '0'),
                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            current -> colors.onAccent
                            active -> colors.accent
                            else -> colors.textMuted
                        },
                    )
                }
                if (idx < steps.lastIndex) {
                    WireDivider(
                        color = if (idx < currentStep) colors.accent else colors.line,
                        thickness = if (idx < currentStep) 2.dp else 1.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Centered wireframe instruction panel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.lineStrong, WireShape)
                    .cornerBrackets(color = colors.accent, length = 12.dp, strokeWidth = 2.dp)
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WireText(
                    text = "// INIT_${(currentStep + 1).toString().padStart(2, '0')}",
                    style = WireTheme.type.label,
                    color = colors.accent,
                )
                Spacer(Modifier.height(14.dp))
                WireText(
                    text = step.title.uppercase(),
                    style = WireTheme.type.display,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                WireText(
                    text = step.subtitle,
                    style = WireTheme.type.body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                step.buttonText?.let { label ->
                    Spacer(Modifier.height(28.dp))
                    val isDone = label == "Done"
                    if (isDone && !isTransportConnected) {
                        WireOutlinedButton(
                            text = "● CONNECTING...",
                            enabled = false,
                            borderColor = colors.accent.copy(alpha = 0.5f),
                            textColor = colors.accent,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        WireButton(
                            text = label,
                            enabled = if (isDone) isTransportConnected else true,
                            onClick = {
                                step.buttonAction?.let { action ->
                                    action.invoke()
                                    return@WireButton
                                }
                                step.url?.let { url ->
                                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        WireDivider(color = colors.line)

        // Bottom Prev / Next bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WireOutlinedButton(
                text = "Prev",
                leadingIcon = R.drawable.ic_keyboard_arrow_left,
                borderColor = colors.line,
                enabled = currentStep > 0,
                onClick = { if (currentStep > 0) currentStep-- },
            )

            WireText(
                text = "${currentStep + 1} / ${steps.size}",
                style = WireTheme.type.label,
                color = colors.textSecondary,
            )

            WireOutlinedButton(
                text = "Next",
                borderColor = if (currentStep < steps.lastIndex) colors.accent else colors.line,
                textColor = if (currentStep < steps.lastIndex) colors.accent else colors.textMuted,
                enabled = currentStep < steps.lastIndex,
                onClick = { if (currentStep < steps.lastIndex) currentStep++ },
            )
        }
    }
}
