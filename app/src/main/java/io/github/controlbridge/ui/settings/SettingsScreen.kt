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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.controlbridge.NeonAccent
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.ui.common.ComposePreview
import io.github.controlbridge.ui.components.PlayStationSymbol
import io.github.controlbridge.ui.components.PsFaceSymbol
import io.github.controlbridge.ui.components.WireChip
import io.github.controlbridge.ui.components.WireDialog
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireRadioIndicator
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireSegmentedControl
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireSwitch
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable
import io.github.controlbridge.utils.settings.GlobalConfig

data class IntOption(
    val value: Int,
    val label: String
)

@Preview
@Composable
fun SettingsScreenPreview() {
    ComposePreview {
        SettingsScreen()
    }
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    navigateTo: ((String) -> Unit)? = null
) {
    val colors = WireTheme.colors
    val currentAccent by GlobalConfig.neonAccentFlow.collectAsState(initial = GlobalConfig.NEON_ACCENT.string)
    val accentPreset = remember(currentAccent) { NeonAccent.fromId(currentAccent) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = "Options",
            subtitle = "System Configuration",
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                WireSectionHeader(text = "Configuration", accent = true)
            }

            item(key = "theme_settings") {
                NavSettingRow(
                    title = stringResource(R.string.theme_settings),
                    description = "Theme mode · ${accentPreset.displayName}",
                    iconRes = R.drawable.ic_palette,
                    trailingChip = accentPreset.hexLabel,
                    onClick = { navigateTo?.invoke("theme_settings") },
                )
            }

            item(key = "advanced_settings") {
                NavSettingRow(
                    title = stringResource(R.string.advanced_settings),
                    description = stringResource(R.string.advanced_settings_description),
                    iconRes = R.drawable.ic_tune,
                    onClick = { navigateTo?.invoke("advanced_settings") },
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                WireSectionHeader(text = "Info")
            }

            item(key = "about") {
                NavSettingRow(
                    title = stringResource(R.string.about),
                    description = stringResource(R.string.about_desc),
                    iconRes = R.drawable.ic_info,
                    onClick = { navigateTo?.invoke("about") },
                )
            }

            item(key = "disclaimer") {
                NavSettingRow(
                    title = stringResource(R.string.game_ban_warning_section_title),
                    description = stringResource(R.string.disclaimer_description),
                    iconRes = R.drawable.ic_warning,
                    iconTint = colors.danger,
                    onClick = { navigateTo?.invoke("disclaimer") },
                )
            }
        }
    }
}

@Composable
private fun NavSettingRow(
    title: String,
    description: String? = null,
    iconRes: Int? = null,
    iconTint: Color = WireTheme.colors.accent,
    trailingChip: String? = null,
    onClick: () -> Unit,
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .border(1.dp, colors.lineSubtle, WireShape),
                contentAlignment = Alignment.Center,
            ) {
                WireIcon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = title.uppercase(),
                style = WireTheme.type.titleSmall,
                color = colors.textPrimary,
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                WireText(
                    text = description,
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        if (trailingChip != null) {
            WireChip(text = trailingChip, color = colors.accent)
            Spacer(Modifier.width(8.dp))
        }

        WireIcon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Preview
@Composable
fun AdvancedSettingsScreenPreview() {
    ComposePreview {
        AdvancedSettingsScreen()
    }
}

@Composable
fun AdvancedSettingsScreen(
    modifier: Modifier = Modifier,
    navigateTo: ((String) -> Unit)? = null,
    navigateBack: (() -> Unit)? = null
) {
    val colors = WireTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = stringResource(R.string.advanced_settings),
            subtitle = "Core & Display",
            onBack = navigateBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                WireSectionHeader(text = "Subsystems", accent = true)
            }
            item("core_settings") {
                NavSettingRow(
                    title = stringResource(R.string.core_settings),
                    description = "Input rate, haptics, and swipe thresholds",
                    onClick = { navigateTo?.invoke("core_settings") },
                )
            }
            item("display_settings") {
                NavSettingRow(
                    title = stringResource(R.string.display_settings),
                    description = "On-screen telemetry overlays",
                    onClick = { navigateTo?.invoke("display_settings") },
                )
            }
        }
    }
}

@Composable
fun CoreSettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) {
    val colors = WireTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = stringResource(R.string.core_settings),
            subtitle = "Input & Haptics",
            onBack = navigateBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                WireSectionHeader(text = "Polling", accent = true)
            }
            item(key = "input_update_rate") {
                IntSetting(
                    title = "Input update rate",
                    summary = "How many times per second input is sent",
                    value = { GlobalConfig.INPUT_UPDATE_RATE.int },
                    onValueChange = { GlobalConfig.INPUT_UPDATE_RATE.int = it },
                    labelsId = R.array.input_update_rate_labels,
                    valuesId = R.array.input_update_rate_values
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                WireSectionHeader(text = "Haptics")
            }
            item(key = "enable_rumble") {
                SwitchSetting(
                    title = "Enable Haptic Feedback",
                    summary = "Uses your phone's vibration to simulate controller rumble (may vary by device)",
                    value = { GlobalConfig.ENABLE_RUMBLE.boolean },
                    onValueChange = { GlobalConfig.ENABLE_RUMBLE.boolean = it }
                )
            }
            item(key = "enable_ui_haptics") {
                SwitchSetting(
                    title = "Enable Control Haptics",
                    summary = "Mild vibration when tapping buttons, using the analog stick, or performing swipe actions",
                    value = { GlobalConfig.ENABLE_UI_HAPTICS.boolean },
                    onValueChange = { GlobalConfig.ENABLE_UI_HAPTICS.boolean = it }
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                WireSectionHeader(text = "Gestures")
            }
            item(key = "swipe_hold_delay") {
                IntSetting(
                    title = "Swipe vs Hold Delay",
                    summary = "Time window before a touch is considered a hold to charge power. Higher values give more time to swipe without accidental taps.",
                    value = { GlobalConfig.SWIPE_HOLD_DELAY.int },
                    onValueChange = { GlobalConfig.SWIPE_HOLD_DELAY.int = it },
                    labelsId = R.array.swipe_hold_delay_labels,
                    valuesId = R.array.swipe_hold_delay_values
                )
            }
            item(key = "swipe_sensitivity") {
                IntSetting(
                    title = "Swipe Sensitivity",
                    summary = "Minimum drag distance to recognize a swipe direction",
                    value = { GlobalConfig.SWIPE_DISTANCE_THRESHOLD.int },
                    onValueChange = { GlobalConfig.SWIPE_DISTANCE_THRESHOLD.int = it },
                    labelsId = R.array.swipe_sensitivity_labels,
                    valuesId = R.array.swipe_sensitivity_values
                )
            }
        }
    }
}

@Composable
fun DisplaySettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) {
    val colors = WireTheme.colors
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = stringResource(R.string.display_settings),
            subtitle = "HUD & Button Format",
            onBack = navigateBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WireSectionHeader(text = "Controller Format", accent = true)
                WireSegmentedControl(
                    options = listOf("Xbox", "PlayStation"),
                    selectedIndex = if (buttonStyle == ButtonStyle.PLAYSTATION) 1 else 0,
                    onSelect = { idx ->
                        GlobalConfig.BUTTON_STYLE.string =
                            if (idx == 1) ButtonStyle.PLAYSTATION.id else ButtonStyle.XBOX.id
                    },
                )
                Spacer(Modifier.height(4.dp))
                WireText(
                    text = if (buttonStyle == ButtonStyle.PLAYSTATION) {
                        "PlayStation icons (✕, ○, □, △, L1, R1, L2, R2, OPT, SHR)."
                    } else {
                        "Default Xbox layout (A, B, X, Y, LB, RB, LT, RT)."
                    },
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }

            item {
                WireSectionHeader(text = "Telemetry")
            }
            item(key = "show_latency") {
                SwitchSetting(
                    title = "Show Latency",
                    summary = "Display live millisecond RTT readout in controller view",
                    value = { GlobalConfig.SHOW_LATENCY.boolean },
                    onValueChange = { GlobalConfig.SHOW_LATENCY.boolean = it }
                )
            }
        }
    }
}

@Preview
@Composable
fun ThemeSettingsScreenPreview() {
    ComposePreview {
        ThemeSettingsScreen()
    }
}

@Composable
fun ThemeSettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) {
    val colors = WireTheme.colors
    val themeMode by GlobalConfig.themeMode.collectAsState(initial = GlobalConfig.THEME_MODE.int)
    val neonAccentId by GlobalConfig.neonAccentFlow.collectAsState(initial = GlobalConfig.NEON_ACCENT.string)
    val fullNeonMode by GlobalConfig.fullNeonModeFlow.collectAsState(initial = GlobalConfig.FULL_NEON_MODE.boolean)
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }

    val selectedSegment = when (themeMode) {
        2 -> 0 // Dark
        0 -> 1 // System
        1 -> 2 // Light
        else -> 0
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WireTopBar(
            title = stringResource(R.string.theme_settings),
            subtitle = "Wireframe & Neon Accent",
            onBack = navigateBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live interactive preview box
            item {
                WireSectionHeader(text = "Live Preview", accent = true)
                ThemePreviewPanel(buttonStyle = buttonStyle)
            }

            // Button label format switcher (Xbox default / PlayStation)
            item {
                WireSectionHeader(text = "Button Format")
                WireSegmentedControl(
                    options = listOf("Xbox", "PlayStation"),
                    selectedIndex = if (buttonStyle == ButtonStyle.PLAYSTATION) 1 else 0,
                    onSelect = { idx ->
                        GlobalConfig.BUTTON_STYLE.string =
                            if (idx == 1) ButtonStyle.PLAYSTATION.id else ButtonStyle.XBOX.id
                    },
                )
            }

            // Theme mode switcher (Dark / System / Light)
            item {
                WireSectionHeader(text = "Theme Mode")
                WireSegmentedControl(
                    options = listOf("Dark", "System", "Light"),
                    selectedIndex = selectedSegment,
                    onSelect = { idx ->
                        GlobalConfig.THEME_MODE.int = when (idx) {
                            0 -> 2 // Pure Black Dark
                            1 -> 0 // System (no Material You)
                            else -> 1 // Light
                        }
                    },
                )
                Spacer(Modifier.height(4.dp))
                WireText(
                    text = "Dark mode uses pure OLED black (#000000) with crisp wireframe strokes.",
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Full neon lines & text toggle
            item {
                WireSectionHeader(text = "Line & Text Mode")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.line, WireShape)
                        .wireClickable { GlobalConfig.FULL_NEON_MODE.boolean = !fullNeonMode }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        WireText(
                            text = "FULL NEON WIREFRAME",
                            style = WireTheme.type.titleSmall,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(3.dp))
                        WireText(
                            text = if (fullNeonMode) {
                                "All lines and primary text tinted with selected neon hue."
                            } else {
                                "White lines and text paired with neon accent highlights."
                            },
                            style = WireTheme.type.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    WireSwitch(
                        checked = fullNeonMode,
                        onCheckedChange = { GlobalConfig.FULL_NEON_MODE.boolean = it },
                    )
                }
            }

            // Switchable Neon Accent Color grid
            item {
                WireSectionHeader(text = "Neon Accent Color")
                val pairs = NeonAccent.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairs.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowPresets.forEach { preset ->
                                val isSelected = preset.id == neonAccentId
                                val swatchColor = if (colors.isDark) preset.darkColor else preset.lightColor
                                NeonSwatchTile(
                                    preset = preset,
                                    swatchColor = swatchColor,
                                    isSelected = isSelected,
                                    onClick = { GlobalConfig.NEON_ACCENT.string = preset.id },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowPresets.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ThemePreviewPanel(buttonStyle: ButtonStyle = ButtonStyle.XBOX) {
    val colors = WireTheme.colors
    val isPs = buttonStyle == ButtonStyle.PLAYSTATION
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background, WireShape)
            .border(1.dp, colors.lineStrong, WireShape)
            .cornerBrackets(color = colors.accent, length = 10.dp, strokeWidth = 2.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(colors.accent)
                )
                Spacer(Modifier.width(8.dp))
                WireText(
                    text = "PAD_01 // ${if (isPs) "PS" else "XBOX"}",
                    style = WireTheme.type.label,
                    color = colors.textPrimary,
                )
            }
            WireChip(text = "2.4 MS", color = colors.accent, filled = true)
        }

        WireDivider(color = colors.line)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Mini wireframe analog + buttons preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(1.5.dp, colors.lineStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .border(1.5.dp, colors.accent, CircleShape)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val buttons = listOf(
                        Triple("A", PsFaceSymbol.CROSS, true),
                        Triple("B", PsFaceSymbol.CIRCLE, false),
                        Triple("X", PsFaceSymbol.SQUARE, false),
                    )
                    buttons.forEach { (xboxLabel, psSymbol, active) ->
                        val fg = if (active) colors.accent else colors.textPrimary
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(if (active) colors.accentDim else Color.Transparent, CircleShape)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) colors.accent else colors.lineStrong,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isPs) {
                                PlayStationSymbol(
                                    symbol = psSymbol,
                                    tint = fg,
                                    size = 13.dp,
                                    strokeWidth = 1.5.dp,
                                )
                            } else {
                                WireText(
                                    text = xboxLabel,
                                    style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }

            WireSwitch(checked = true, onCheckedChange = {})
        }
    }
}

@Composable
private fun NeonSwatchTile(
    preset: NeonAccent,
    swatchColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WireTheme.colors
    Row(
        modifier = modifier
            .background(
                if (isSelected) swatchColor.copy(alpha = 0.12f) else Color.Transparent,
                WireShape,
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) swatchColor else colors.line,
                shape = WireShape,
            )
            .wireClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(swatchColor, WireShape)
                .border(1.dp, colors.lineStrong.copy(alpha = 0.4f), WireShape)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = preset.displayName.uppercase(),
                style = WireTheme.type.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isSelected) swatchColor else colors.textPrimary,
                maxLines = 1,
            )
            WireText(
                text = preset.hexLabel,
                style = WireTheme.type.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        if (isSelected) {
            WireText(
                text = "●",
                style = WireTheme.type.labelSmall,
                color = swatchColor,
            )
        }
    }
}

@Composable
fun IntSetting(
    title: String,
    summary: String? = null,
    value: () -> Int,
    onValueChange: (Int) -> Unit,
    labelsId: Int,
    valuesId: Int
) {
    val context = LocalContext.current
    val colors = WireTheme.colors

    val labels = context.resources.getStringArray(labelsId)
    val values = context.resources.getIntArray(valuesId)

    val options = remember(labelsId, valuesId) {
        values.mapIndexed { index, v ->
            IntOption(
                value = v,
                label = labels.getOrElse(index) { v.toString() }
            )
        }
    }

    var currentValue by rememberSaveable { mutableIntStateOf(value()) }
    var showDialog by remember { mutableStateOf(false) }
    val currentLabel = options.firstOrNull { it.value == currentValue }?.label ?: currentValue.toString()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable { showDialog = true }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = title.uppercase(),
                style = WireTheme.type.titleSmall,
                color = colors.textPrimary,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                WireText(
                    text = summary,
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(6.dp))
            WireText(
                text = "[ $currentLabel ]",
                style = WireTheme.type.monoSmall,
                color = colors.accent,
            )
        }
        Spacer(Modifier.width(8.dp))
        WireIcon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }

    if (showDialog) {
        WireDialog(
            onDismissRequest = { showDialog = false },
            title = title,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { option ->
                        val selected = option.value == currentValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (selected) colors.accentDim else Color.Transparent, WireShape)
                                .border(
                                    1.dp,
                                    if (selected) colors.accent else colors.lineSubtle,
                                    WireShape,
                                )
                                .wireClickable {
                                    currentValue = option.value
                                    onValueChange(option.value)
                                    showDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WireRadioIndicator(selected = selected)
                            Spacer(Modifier.width(12.dp))
                            WireText(
                                text = option.label,
                                style = WireTheme.type.mono,
                                color = if (selected) colors.accent else colors.textPrimary,
                            )
                        }
                    }
                }
            },
            footer = {
                WireTextButton(
                    text = "Close",
                    color = colors.textSecondary,
                    onClick = { showDialog = false },
                )
            },
        )
    }
}

@Composable
fun SwitchSetting(
    title: String,
    summary: String? = null,
    value: () -> Boolean,
    onValueChange: (Boolean) -> Unit
) {
    val colors = WireTheme.colors
    var checked by rememberSaveable { mutableStateOf(value()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable {
                checked = !checked
                onValueChange(checked)
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = title.uppercase(),
                style = WireTheme.type.titleSmall,
                color = colors.textPrimary,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                WireText(
                    text = summary,
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        WireSwitch(
            checked = checked,
            onCheckedChange = {
                checked = it
                onValueChange(it)
            },
        )
    }
}
