/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import io.github.controlbridge.theme.ControlBridgeTypography
import io.github.controlbridge.theme.WireTypography
import io.github.controlbridge.utils.settings.GlobalConfig

/**
 * Curated switchable neon accents designed for pure OLED black wireframe UI.
 * Each preset also provides a high-contrast light-mode ink variant.
 */
enum class NeonAccent(
    val id: String,
    val displayName: String,
    val hexLabel: String,
    val darkColor: Color,
    val lightColor: Color,
    val onDarkColor: Color = Color(0xFF000000),
    val onLightColor: Color = Color(0xFFFFFFFF),
) {
    WHITE(
        id = "pure_white",
        displayName = "Pure White",
        hexLabel = "#FFFFFF",
        darkColor = Color(0xFFFFFFFF),
        lightColor = Color(0xFF000000),
    ),
    CYAN(
        id = "neon_cyan",
        displayName = "Neon Cyan",
        hexLabel = "#00F0FF",
        darkColor = Color(0xFF00F0FF),
        lightColor = Color(0xFF006E7A),
    ),
    GREEN(
        id = "neon_green",
        displayName = "Matrix Green",
        hexLabel = "#00FF88",
        darkColor = Color(0xFF00FF88),
        lightColor = Color(0xFF007542),
    ),
    AMBER(
        id = "neon_amber",
        displayName = "Signal Amber",
        hexLabel = "#FFB800",
        darkColor = Color(0xFFFFB800),
        lightColor = Color(0xFF9E6400),
    ),
    MAGENTA(
        id = "neon_magenta",
        displayName = "Laser Magenta",
        hexLabel = "#FF2ED1",
        darkColor = Color(0xFFFF2ED1),
        lightColor = Color(0xFF9C007B),
    ),
    LIME(
        id = "neon_lime",
        displayName = "Acid Lime",
        hexLabel = "#B8FF00",
        darkColor = Color(0xFFB8FF00),
        lightColor = Color(0xFF4A6B00),
    ),
    BLUE(
        id = "neon_blue",
        displayName = "Electric Blue",
        hexLabel = "#4D8BFF",
        darkColor = Color(0xFF4D8BFF),
        lightColor = Color(0xFF1442B8),
    ),
    CORAL(
        id = "neon_coral",
        displayName = "Pulse Red",
        hexLabel = "#FF3B5C",
        darkColor = Color(0xFFFF3B5C),
        lightColor = Color(0xFFB80F30),
    );

    companion object {
        fun fromId(id: String): NeonAccent = entries.firstOrNull { it.id == id } ?: CORAL
    }
}

@Immutable
data class WireColors(
    val isDark: Boolean,
    val accentPreset: NeonAccent,
    val fullNeon: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val scrim: Color,
    val line: Color,
    val lineSubtle: Color,
    val lineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentDim: Color,
    val accentGlow: Color,
    val danger: Color,
    val success: Color,
)

fun buildWireColors(
    darkTheme: Boolean,
    accentPreset: NeonAccent,
    fullNeon: Boolean,
): WireColors {
    val isMono = accentPreset == NeonAccent.WHITE
    return if (darkTheme) {
        val accent = accentPreset.darkColor
        val useFullNeon = fullNeon && !isMono
        WireColors(
            isDark = true,
            accentPreset = accentPreset,
            fullNeon = fullNeon,
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceElevated = Color(0xFF060606),
            scrim = Color(0xCC000000),
            line = if (useFullNeon) accent.copy(alpha = 0.34f) else Color(0xFF323232),
            lineSubtle = if (useFullNeon) accent.copy(alpha = 0.16f) else Color(0xFF1A1A1A),
            lineStrong = if (useFullNeon) accent else Color(0xFFFFFFFF),
            textPrimary = if (useFullNeon) accent else Color(0xFFFFFFFF),
            textSecondary = if (useFullNeon) accent.copy(alpha = 0.68f) else Color(0xFF9A9A9A),
            textMuted = if (useFullNeon) accent.copy(alpha = 0.40f) else Color(0xFF5A5A5A),
            accent = accent,
            onAccent = Color(0xFF000000),
            accentDim = accent.copy(alpha = 0.14f),
            accentGlow = accent.copy(alpha = 0.45f),
            danger = Color(0xFFFF2E5B),
            success = if (accentPreset == NeonAccent.GREEN) accent else Color(0xFF00FF9C),
        )
    } else {
        val accent = accentPreset.lightColor
        val useFullNeon = fullNeon && !isMono
        WireColors(
            isDark = false,
            accentPreset = accentPreset,
            fullNeon = fullNeon,
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF6F6F6),
            scrim = Color(0xAAFFFFFF),
            line = if (useFullNeon) accent.copy(alpha = 0.32f) else Color(0xFFD0D0D0),
            lineSubtle = if (useFullNeon) accent.copy(alpha = 0.15f) else Color(0xFFE8E8E8),
            lineStrong = if (useFullNeon) accent else Color(0xFF000000),
            textPrimary = if (useFullNeon) accent else Color(0xFF000000),
            textSecondary = if (useFullNeon) accent.copy(alpha = 0.72f) else Color(0xFF555555),
            textMuted = if (useFullNeon) accent.copy(alpha = 0.44f) else Color(0xFF949494),
            accent = accent,
            onAccent = Color(0xFFFFFFFF),
            accentDim = accent.copy(alpha = 0.10f),
            accentGlow = accent.copy(alpha = 0.35f),
            danger = Color(0xFFC70A35),
            success = if (accentPreset == NeonAccent.GREEN) accent else Color(0xFF007A48),
        )
    }
}

val LocalWireColors = staticCompositionLocalOf {
    buildWireColors(darkTheme = true, accentPreset = NeonAccent.CORAL, fullNeon = false)
}

val LocalWireTypography = staticCompositionLocalOf {
    ControlBridgeTypography
}

object WireTheme {
    val colors: WireColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWireColors.current

    val type: WireTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalWireTypography.current
}

@Composable
fun ControlBridgeTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val activity = view.context as? Activity

    val themeMode by GlobalConfig.themeMode.collectAsState(initial = GlobalConfig.THEME_MODE.int)
    val neonAccentId by GlobalConfig.neonAccentFlow.collectAsState(initial = GlobalConfig.NEON_ACCENT.string)
    val fullNeonMode by GlobalConfig.fullNeonModeFlow.collectAsState(initial = GlobalConfig.FULL_NEON_MODE.boolean)

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        1 -> false // Light
        2 -> true  // Dark (Pure Black)
        else -> systemDark // System (still zero Material You)
    }

    val accentPreset = remember(neonAccentId) { NeonAccent.fromId(neonAccentId) }
    val wireColors = remember(darkTheme, accentPreset, fullNeonMode) {
        buildWireColors(darkTheme = darkTheme, accentPreset = accentPreset, fullNeon = fullNeonMode)
    }

    SideEffect {
        activity?.window?.apply {
            statusBarColor = android.graphics.Color.TRANSPARENT
            navigationBarColor = android.graphics.Color.TRANSPARENT
            isNavigationBarContrastEnforced = false
            val insetsController = WindowInsetsControllerCompat(this, decorView)
            insetsController.isAppearanceLightNavigationBars = !darkTheme
            insetsController.isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalWireColors provides wireColors,
        LocalWireTypography provides ControlBridgeTypography,
        content = content,
    )
}
