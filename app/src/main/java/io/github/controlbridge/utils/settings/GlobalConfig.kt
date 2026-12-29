/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */


package io.github.controlbridge.utils.settings

import android.content.Context
import android.util.Log
import io.github.controlbridge.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ConfigModel(
    // Setup
    val initialSetupFinished: Boolean = BuildConfig.DEBUG,
    val gameBanWarningAcknowledged: Boolean = false,
    // Advanced Settings
    // (Core)
    val inputUpdateRate: Int = 500,
    val enableRumble: Boolean = true,
    val enableUiHaptics: Boolean = true,
    val swipeHoldDelay: Int = 100,
    val swipeDistanceThreshold: Int = 25,
    // (Display)
    val showLatency: Boolean = true,
    val buttonStyle: String = "xbox", // "xbox" or "playstation"
    // Theme Settings
    val themeMode: Int = 2, // 0 = System, 1 = Light, 2 = Dark (Pure Black)
    val neonAccent: String = "neon_coral",
    val fullNeonMode: Boolean = false
)

object GlobalConfig {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private const val LOG_TAG = "GlobalConfig"

    private lateinit var configFile: File
    private var config: ConfigModel = ConfigModel()

    private val _configFlow = MutableStateFlow(ConfigModel())
    val configFlow: StateFlow<ConfigModel> = _configFlow.asStateFlow()

    val themeMode = configFlow.map { it.themeMode }.distinctUntilChanged()
    val neonAccentFlow = configFlow.map { it.neonAccent }.distinctUntilChanged()
    val fullNeonModeFlow = configFlow.map { it.fullNeonMode }.distinctUntilChanged()
    val buttonStyleFlow = configFlow.map { it.buttonStyle }.distinctUntilChanged()
    val enableRumbleFlow = configFlow.map { it.enableRumble }.distinctUntilChanged()
    val enableUiHapticsFlow = configFlow.map { it.enableUiHaptics }.distinctUntilChanged()
    val showLatencyFlow = configFlow.map { it.showLatency }.distinctUntilChanged()
    val swipeHoldDelayFlow = configFlow.map { it.swipeHoldDelay }.distinctUntilChanged()
    val swipeDistanceThresholdFlow = configFlow.map { it.swipeDistanceThreshold }.distinctUntilChanged()

    fun init(context: Context) {
        configFile = File(context.getExternalFilesDir(null), "config.json")

        if (configFile.exists()) {
            val content = configFile.readText()
            config = json.decodeFromString(content)
            _configFlow.value = config
        } else {
            save()
        }

        Log.i(LOG_TAG, "Initialized")
    }

    private fun save() {
        configFile.writeText(json.encodeToString(config))
        _configFlow.value = config
    }

    // Setup
    object INITIAL_SETUP_FINISHED {
        var boolean: Boolean
            get() = config.initialSetupFinished
            set(value) {
                config = config.copy(initialSetupFinished = value)
                save()
            }
    }

    object GAME_BAN_WARNING_ACKNOWLEDGED {
        var boolean: Boolean
            get() = config.gameBanWarningAcknowledged
            set(value) {
                config = config.copy(gameBanWarningAcknowledged = value)
                save()
            }
    }

    // Advanced Settings
    // (Core)
    object INPUT_UPDATE_RATE {
        var int: Int
            get() = config.inputUpdateRate
            set(value) {
                config = config.copy(inputUpdateRate = value)
                save()
            }
    }

    object ENABLE_RUMBLE {
        var boolean: Boolean
            get() = config.enableRumble
            set(value) {
                config = config.copy(enableRumble = value)
                save()
            }
    }

    object ENABLE_UI_HAPTICS {
        var boolean: Boolean
            get() = config.enableUiHaptics
            set(value) {
                config = config.copy(enableUiHaptics = value)
                save()
            }
    }

    object SWIPE_HOLD_DELAY {
        var int: Int
            get() = config.swipeHoldDelay
            set(value) {
                config = config.copy(swipeHoldDelay = value)
                save()
            }
    }

    object SWIPE_DISTANCE_THRESHOLD {
        var int: Int
            get() = config.swipeDistanceThreshold
            set(value) {
                config = config.copy(swipeDistanceThreshold = value)
                save()
            }
    }

    // (Display)
    object SHOW_LATENCY {
        var boolean: Boolean
            get() = config.showLatency
            set(value) {
                config = config.copy(showLatency = value)
                save()
            }
    }

    object BUTTON_STYLE {
        var string: String
            get() = config.buttonStyle
            set(value) {
                config = config.copy(buttonStyle = value)
                save()
            }
    }

    // Theme Settings
    object THEME_MODE {
        var int: Int
            get() = config.themeMode
            set(value) {
                config = config.copy(themeMode = value)
                save()
            }
    }

    object NEON_ACCENT {
        var string: String
            get() = config.neonAccent
            set(value) {
                config = config.copy(neonAccent = value)
                save()
            }
    }

    object FULL_NEON_MODE {
        var boolean: Boolean
            get() = config.fullNeonMode
            set(value) {
                config = config.copy(fullNeonMode = value)
                save()
            }
    }
}
