/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireOutlinedButton
import io.github.controlbridge.ui.components.WireRadioIndicator
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.delay

internal const val RECEIVER_RELEASES_URL =
    "https://github.com/najisheheem05/ControlBridgeReceiver/releases/latest"
internal const val VIGEM_RELEASES_URL =
    "https://github.com/nefarius/ViGEmBus/releases/latest"

enum class ReceiverPlatform(
    val id: String,
    val label: String,
    val shortTag: String,
    val description: String,
) {
    WINDOWS(
        id = "windows",
        label = "Windows",
        shortTag = "WIN",
        description = "Windows 10 / 11 with ViGEmBus driver",
    ),
    LINUX(
        id = "linux",
        label = "Linux",
        shortTag = "LNX",
        description = "Linux desktop with kernel uinput module",
    ),
}

enum class SetupStepKind {
    PLATFORM_SELECT,
    INFO,
    CONNECT,
}

data class SetupCommand(
    val label: String,
    val command: String,
    val copyable: Boolean = true,
)

data class SetupStep(
    val title: String,
    val subtitle: String,
    val kind: SetupStepKind = SetupStepKind.INFO,
    val buttonText: String? = null,
    val buttonAction: (() -> Unit)? = null,
    val url: String? = null,
    val commands: List<SetupCommand> = emptyList(),
    val note: String? = null,
)

internal fun buildSetupSteps(platform: ReceiverPlatform): List<SetupStep> {
    val platformStep = SetupStep(
        title = "Receiver Platform",
        subtitle = "Select the OS running ControlBridgeReceiver on your PC",
        kind = SetupStepKind.PLATFORM_SELECT,
    )

    val connectStep = SetupStep(
        title = "Connect Devices",
        subtitle = "Make sure both devices are on the same Wi-Fi network",
        kind = SetupStepKind.CONNECT,
    )

    return when (platform) {
        ReceiverPlatform.WINDOWS -> listOf(
            platformStep,
            SetupStep(
                title = "Setup Windows Receiver",
                subtitle = "Download ControlBridgeReceiver.exe on your Windows PC",
                buttonText = "Download Receiver",
                url = RECEIVER_RELEASES_URL,
            ),
            SetupStep(
                title = "Install ViGEmBus",
                subtitle = "Install the ViGEmBus driver so Windows recognizes the virtual Xbox 360 controller",
                buttonText = "Download ViGEmBus",
                url = VIGEM_RELEASES_URL,
            ),
            SetupStep(
                title = "Run Receiver",
                subtitle = "Launch ControlBridgeReceiver.exe and allow inbound UDP ports in Windows Firewall if prompted",
                commands = listOf(
                    SetupCommand(
                        label = "UDP PORTS",
                        command = "UDP 8083  // Discovery\nUDP 8082  // Controller input",
                        copyable = false,
                    ),
                ),
                note = "Allow access on your Private network profile.",
            ),
            connectStep,
        )

        ReceiverPlatform.LINUX -> listOf(
            platformStep,
            SetupStep(
                title = "Setup Linux Receiver",
                subtitle = "Download the Linux ControlBridgeReceiver binary on your PC",
                buttonText = "Download Receiver",
                url = RECEIVER_RELEASES_URL,
                note = "Run chmod +x ControlBridgeReceiver after downloading if needed.",
            ),
            SetupStep(
                title = "Enable uinput",
                subtitle = "Load the kernel uinput module and grant /dev/uinput access if denied",
                commands = listOf(
                    SetupCommand(
                        label = "LOAD MODULE",
                        command = "sudo modprobe uinput",
                    ),
                    SetupCommand(
                        label = "UDEV RULE (IF ACCESS DENIED)",
                        command = "KERNEL==\"uinput\", SUBSYSTEM==\"misc\", OPTIONS+=\"static_node=uinput\", TAG+=\"uaccess\"",
                    ),
                    SetupCommand(
                        label = "RELOAD UDEV & MODULE",
                        command = "sudo udevadm control --reload-rules && sudo udevadm trigger\nsudo modprobe -r uinput && sudo modprobe uinput",
                    ),
                ),
            ),
            SetupStep(
                title = "Run & Allow UDP",
                subtitle = "Run ControlBridgeReceiver and allow inbound UDP ports 8082 and 8083 from your phone",
                commands = listOf(
                    SetupCommand(
                        label = "UFW",
                        command = "sudo ufw allow from PHONE_IP to any port 8083 proto udp\nsudo ufw allow from PHONE_IP to any port 8082 proto udp",
                    ),
                    SetupCommand(
                        label = "FIREWALLD",
                        command = "sudo firewall-cmd --permanent --zone=public --add-rich-rule='rule family=\"ipv4\" source address=\"PHONE_IP/32\" port port=\"8083\" protocol=\"udp\" accept'\nsudo firewall-cmd --permanent --zone=public --add-rich-rule='rule family=\"ipv4\" source address=\"PHONE_IP/32\" port port=\"8082\" protocol=\"udp\" accept'\nsudo firewall-cmd --reload",
                    ),
                ),
                note = "Replace PHONE_IP with your phone's local Wi-Fi IP address.",
            ),
            connectStep,
        )
    }
}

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

    var selectedPlatform by remember { mutableStateOf(ReceiverPlatform.WINDOWS) }
    val steps = remember(selectedPlatform) { buildSetupSteps(selectedPlatform) }

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep.coerceIn(0, steps.lastIndex)]
    val stepNumber = (currentStep + 1).toString().padStart(2, '0')
    val totalSteps = steps.size.toString().padStart(2, '0')

    val completeSetup = {
        GlobalConfig.INITIAL_SETUP_FINISHED.boolean = true
        navigateTo?.invoke("HOME")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        WireTopBar(
            title = "Setup",
            subtitle = if (currentStep == 0) {
                "Step $stepNumber / $totalSteps"
            } else {
                "${selectedPlatform.label.uppercase()} · Step $stepNumber / $totalSteps"
            },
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
                        )
                        .wireClickable { currentStep = idx },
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

        // Centered wireframe instruction panel (scrollable for command blocks on compact screens)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.lineStrong, WireShape)
                    .cornerBrackets(color = colors.accent, length = 12.dp, strokeWidth = 2.dp)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WireText(
                    text = if (currentStep == 0) {
                        "// INIT_$stepNumber"
                    } else {
                        "// ${selectedPlatform.shortTag} // INIT_$stepNumber"
                    },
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

                when (step.kind) {
                    SetupStepKind.PLATFORM_SELECT -> {
                        Spacer(Modifier.height(24.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ReceiverPlatform.entries.forEach { platform ->
                                PlatformOptionCard(
                                    platform = platform,
                                    selected = selectedPlatform == platform,
                                    onClick = { selectedPlatform = platform },
                                )
                            }
                        }
                    }

                    SetupStepKind.INFO -> {
                        if (step.commands.isNotEmpty()) {
                            Spacer(Modifier.height(20.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                step.commands.forEach { cmd ->
                                    CommandBlock(command = cmd)
                                }
                            }
                        }

                        step.note?.let { note ->
                            Spacer(Modifier.height(14.dp))
                            WireText(
                                text = note,
                                style = WireTheme.type.monoSmall,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }

                        step.buttonText?.let { label ->
                            Spacer(Modifier.height(24.dp))
                            WireButton(
                                text = label,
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

                    SetupStepKind.CONNECT -> {
                        Spacer(Modifier.height(22.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isTransportConnected) colors.accentDim else Color.Transparent,
                                    WireShape,
                                )
                                .border(
                                    1.dp,
                                    if (isTransportConnected) colors.accent else colors.line,
                                    WireShape,
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            WireText(
                                text = if (isTransportConnected) {
                                    "● RECEIVER CONNECTED"
                                } else {
                                    "● NO RECEIVER CONNECTED"
                                },
                                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isTransportConnected) colors.accent else colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        WireText(
                            text = if (isTransportConnected) {
                                "Ready to start playing on ${selectedPlatform.label}."
                            } else {
                                "Searching on your Wi-Fi network. You can proceed now and connect later from the home screen."
                            },
                            style = WireTheme.type.monoSmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(24.dp))
                        WireButton(
                            text = if (isTransportConnected) "Done" else "Continue Without Receiver",
                            onClick = { completeSetup() },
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

            if (currentStep < steps.lastIndex) {
                WireOutlinedButton(
                    text = "Next",
                    borderColor = colors.accent,
                    textColor = colors.accent,
                    onClick = { currentStep++ },
                )
            } else {
                WireOutlinedButton(
                    text = "Finish",
                    borderColor = colors.accent,
                    textColor = colors.accent,
                    onClick = { completeSetup() },
                )
            }
        }
    }
}

@Composable
private fun PlatformOptionCard(
    platform: ReceiverPlatform,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) colors.accentDim else colors.background,
                WireShape,
            )
            .border(
                1.dp,
                if (selected) colors.accent else colors.lineStrong.copy(alpha = 0.6f),
                WireShape,
            )
            .wireClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WireRadioIndicator(selected = selected)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WireText(
                    text = platform.label.uppercase(),
                    style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) colors.accent else colors.textPrimary,
                )
                WireText(
                    text = "[${platform.shortTag}]",
                    style = WireTheme.type.monoSmall,
                    color = colors.textMuted,
                )
            }
            Spacer(Modifier.height(3.dp))
            WireText(
                text = platform.description,
                style = WireTheme.type.monoSmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun CommandBlock(command: SetupCommand) {
    val context = LocalContext.current
    val colors = WireTheme.colors
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background, WireShape)
            .border(1.dp, colors.line, WireShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceElevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WireText(
                text = command.label,
                style = WireTheme.type.labelSmall,
                color = colors.textSecondary,
            )
            if (command.copyable) {
                Row(
                    modifier = Modifier.wireClickable {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(command.label, command.command)
                        )
                        copied = true
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WireIcon(
                        painter = painterResource(R.drawable.ic_content_copy),
                        contentDescription = "Copy command",
                        tint = if (copied) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(12.dp),
                    )
                    WireText(
                        text = if (copied) "COPIED" else "COPY",
                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (copied) colors.accent else colors.textSecondary,
                    )
                }
            }
        }
        WireDivider(color = colors.line)
        WireText(
            text = command.command,
            style = WireTheme.type.monoSmall,
            color = colors.textPrimary,
            softWrap = false,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}
