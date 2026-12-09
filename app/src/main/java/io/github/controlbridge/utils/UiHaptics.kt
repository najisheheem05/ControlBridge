/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.controlbridge.utils

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.controlbridge.ControlBridgeApplication
import io.github.controlbridge.utils.settings.GlobalConfig

/**
 * Mild haptic feedback for on-screen controls. Respects the user's
 * "Enable Control Haptics" setting and is throttled so rapid touch events
 * do not overwhelm the vibrator.
 */
object UiHaptics {

    private const val TICK_DURATION_MS = 12L
    private const val TICK_AMPLITUDE = 60
    private const val MIN_INTERVAL_MS = 40L

    private val vibrator: Vibrator? by lazy {
        ControlBridgeApplication.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastTickTime = 0L

    fun tick(force: Boolean = false) {
        if (!GlobalConfig.ENABLE_UI_HAPTICS.boolean) return

        val vibrator = vibrator ?: return
        if (!vibrator.hasVibrator()) return

        val now = SystemClock.uptimeMillis()
        if (!force) {
            if (now - lastTickTime < MIN_INTERVAL_MS) return
        }
        lastTickTime = now

        vibrator.vibrate(
            VibrationEffect.createOneShot(TICK_DURATION_MS, TICK_AMPLITUDE)
        )
    }
}
