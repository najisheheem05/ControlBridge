/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */


package io.github.controlbridge.ui.main

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.controlbridge.LocalWireColors
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.buildWireColors
import io.github.controlbridge.dialogs.AlertDialogQueue
import io.github.controlbridge.dialogs.AppDialog
import io.github.controlbridge.engine.MacroEngine
import io.github.controlbridge.engine.MappingEngine
import io.github.controlbridge.input.GestureRecognizer
import io.github.controlbridge.input.GyroController
import io.github.controlbridge.models.AnalogStickElement
import io.github.controlbridge.models.ButtonElement
import io.github.controlbridge.models.ButtonShape
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.ControllerElement
import io.github.controlbridge.models.DpadElement
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.GestureType
import io.github.controlbridge.models.GyroTarget
import io.github.controlbridge.models.MAX_BUTTON_AXIS_SCALE
import io.github.controlbridge.models.MAX_BUTTON_LABEL_LENGTH
import io.github.controlbridge.models.MIN_BUTTON_AXIS_SCALE
import io.github.controlbridge.models.MappingAction
import io.github.controlbridge.models.Mode
import io.github.controlbridge.models.Profile
import io.github.controlbridge.models.displayLabel
import io.github.controlbridge.profile.ProfileStorage
import io.github.controlbridge.profile.ProfileStorage.activeMode
import io.github.controlbridge.profile.ProfileStorage.updateElement
import io.github.controlbridge.transport.TransportManager
import io.github.controlbridge.ui.components.PlayStationSymbol
import io.github.controlbridge.ui.components.PsFaceSymbol
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireIconButton
import io.github.controlbridge.ui.components.WireSegmentedControl
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireSlider
import io.github.controlbridge.ui.components.WireSwitch
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextField
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable
import io.github.controlbridge.utils.UiHaptics
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun GPEmulationScreen(
    profile: Profile,
    viewModel: GPEmulationViewModel,
    isEditMode: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentProfile by remember { mutableStateOf(profile) }
    var activeModeId by remember { mutableStateOf(profile.activeModeId) }
    val activeMode = remember(activeModeId, currentProfile) {
        currentProfile.modes.find { it.id == activeModeId } ?: currentProfile.modes.first()
    }

    val defaultProfile = remember { ProfileStorage.createDefaultProfile(profile.name) }

    val controlPointers = remember { mutableSetOf<PointerId>() }
    val buttonBounds = remember { mutableStateMapOf<ButtonElement, Rect>() }

    // Gesture tracking state per pointer
    data class TouchTrack(
        val startPos: Offset,
        val startTimeMs: Long,
        val controlId: String,
        var activeAction: MappingEngine.ActiveAction? = null,
        var currentGesture: GestureType = GestureType.TAP,
        var holdTimerJob: Job? = null
    )
    val pointerTracks = remember { mutableStateMapOf<PointerId, TouchTrack>() }
    val swipeHoldDelayMs by GlobalConfig.swipeHoldDelayFlow.collectAsState(100)
    val swipeDistanceThreshold by GlobalConfig.swipeDistanceThresholdFlow.collectAsState(25)
    val gestureRecognizer = remember(swipeDistanceThreshold) { GestureRecognizer(swipeDistanceThreshold.toFloat()) }
    val macroEngine = remember { MacroEngine(scope) }
    val mappingEngine = remember {
        MappingEngine(macroEngine, scope).also { engine ->
            engine.onModeSwitchRequest = { modeId ->
                activeModeId = modeId
            }
        }
    }

    var selectedElementId by remember { mutableStateOf<String?>(null) }

    val selectedElement = remember(selectedElementId, currentProfile) {
        currentProfile.layout.elements.firstOrNull { it.id == selectedElementId }
    }

    // Mode switch panel
    var showModeSwitchPanel by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, isEditMode, currentProfile) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && isEditMode) {
                val profiles = ProfileStorage.load(context)
                val index = profiles.indexOfFirst { it.id == currentProfile.id }
                if (index != -1) {
                    profiles[index] = currentProfile
                    ProfileStorage.save(context, profiles)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showLatencyIndicator by GlobalConfig.showLatencyFlow.collectAsState(true)
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }
    val baseColors = WireTheme.colors
    val hudColors = remember(baseColors.accentPreset, baseColors.fullNeon) {
        buildWireColors(
            darkTheme = true,
            accentPreset = baseColors.accentPreset,
            fullNeon = baseColors.fullNeon,
        )
    }

    var isLeftStickHeld by remember { mutableStateOf(false) }
    var gyroAxis by remember { mutableStateOf(Offset.Zero) }
    var gyroSensorAvailable by remember { mutableStateOf(true) }
    val latestGyroConfig by rememberUpdatedState(currentProfile.gyro)
    val latestIsLeftStickHeld by rememberUpdatedState(isLeftStickHeld)

    val gyroController = remember(context) {
        GyroController(
            context = context,
            initialConfig = currentProfile.gyro,
            onAxisUpdate = { gx, gy ->
                gyroAxis = Offset(gx, gy)
                when (latestGyroConfig.target) {
                    GyroTarget.LEFT_STICK -> {
                        if (!latestIsLeftStickHeld) {
                            viewModel.transport?.setLeftAxis(gx, gy)
                        }
                    }
                    GyroTarget.RIGHT_STICK -> {
                        viewModel.transport?.setRightAxis(gx, gy)
                    }
                }
            }
        )
    }

    LaunchedEffect(currentProfile.gyro) {
        gyroController.updateConfig(currentProfile.gyro)
    }

    DisposableEffect(lifecycleOwner, isEditMode, currentProfile.gyro.enabled, currentProfile.gyro.axisMode) {
        val shouldRun = currentProfile.gyro.enabled && !isEditMode
        if (shouldRun) {
            gyroSensorAvailable = gyroController.start()
        } else {
            gyroController.stop()
            gyroAxis = Offset.Zero
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (shouldRun) {
                        gyroSensorAvailable = gyroController.start()
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    gyroController.stop()
                    gyroAxis = Offset.Zero
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gyroController.stop()
            gyroAxis = Offset.Zero
        }
    }

    FullScreen()
    CompositionLocalProvider(LocalWireColors provides hudColors) {
    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(isEditMode) {
                    if (isEditMode) {
                        detectTapGestures(
                            onTap = { selectedElementId = null }
                        )
                    }
                }
                .pointerInput(activeMode, swipeHoldDelayMs, gestureRecognizer) {
                    awaitPointerEventScope {
                        var cameraPointer: PointerId? = null
                        var lastPos = Offset.Zero
                        var currentVelocityX = 0f
                        var currentVelocityY = 0f
                        val sensitivity = 0.02f

                        while (true) {
                            if (isEditMode) return@awaitPointerEventScope
                            val event = awaitPointerEvent()

                            event.changes.forEach { change ->
                                if (change.changedToDown()) {
                                    val hit = buttonBounds.entries
                                        .firstOrNull { it.value.contains(change.position) }
                                        ?.key

                                    if (hit != null && hit.enabled) {
                                        UiHaptics.tick()

                                        val hasSwipeMappings = activeMode.mappings.any {
                                            it.controlId == hit.id && (
                                                it.gesture == GestureType.SWIPE_UP ||
                                                it.gesture == GestureType.SWIPE_DOWN ||
                                                it.gesture == GestureType.SWIPE_LEFT ||
                                                it.gesture == GestureType.SWIPE_RIGHT
                                            )
                                        }

                                        val tapMapping = activeMode.mappings.find {
                                            it.controlId == hit.id && it.gesture == GestureType.TAP
                                        }
                                        val tapAction = tapMapping?.action ?: MappingAction.ButtonPress(hit.key)

                                        var initialAction: MappingEngine.ActiveAction? = null
                                        var holdJob: Job? = null

                                        if (!hasSwipeMappings) {
                                            // No swipe mappings: activate immediately at t = 0ms!
                                            initialAction = mappingEngine.startAction(tapAction, activeMode, viewModel.transport)
                                        } else {
                                            // Has swipe mappings: start configurable micro-hold timer for real-time power charge
                                            val currentDelay = swipeHoldDelayMs.toLong()
                                            holdJob = scope.launch(Dispatchers.Default) {
                                                delay(currentDelay)
                                                val track = pointerTracks[change.id] ?: return@launch
                                                if (track.activeAction == null) {
                                                    track.activeAction = mappingEngine.startAction(tapAction, activeMode, viewModel.transport)
                                                }
                                            }
                                        }

                                        pointerTracks[change.id] = TouchTrack(
                                            startPos = change.position,
                                            startTimeMs = System.currentTimeMillis(),
                                            controlId = hit.id,
                                            activeAction = initialAction,
                                            currentGesture = GestureType.TAP,
                                            holdTimerJob = holdJob
                                        )
                                        controlPointers.add(change.id)
                                        return@forEach
                                    }
                                }

                                // Track ongoing button touches — detect swipe mid-drag
                                if (change.pressed && pointerTracks.containsKey(change.id)) {
                                    val track = pointerTracks[change.id] ?: return@forEach

                                    val detectedSwipe = gestureRecognizer.checkSwipe(track.startPos, change.position)
                                    if (detectedSwipe != null && detectedSwipe != track.currentGesture) {
                                        // Swipe detected! Cancel the hold timer so tap is never fired
                                        track.holdTimerJob?.cancel()
                                        track.holdTimerJob = null

                                        val swipeMapping = activeMode.mappings.find {
                                            it.controlId == track.controlId && it.gesture == detectedSwipe
                                        }
                                        if (swipeMapping != null) {
                                            UiHaptics.tick()
                                            track.activeAction?.release()
                                            track.activeAction = mappingEngine.startAction(
                                                swipeMapping.action,
                                                activeMode,
                                                viewModel.transport
                                            )
                                            track.currentGesture = detectedSwipe
                                        }
                                    }
                                    return@forEach
                                }

                                if (change.changedToUp()) {
                                    val track = pointerTracks.remove(change.id)
                                    if (track != null) {
                                        controlPointers.remove(change.id)
                                        track.holdTimerJob?.cancel()

                                        if (track.activeAction != null) {
                                            // Action was active (swipe or 50ms hold) — release it
                                            val durationMs = System.currentTimeMillis() - track.startTimeMs
                                            if (durationMs < 50) {
                                                val actionToRelease = track.activeAction
                                                scope.launch(Dispatchers.Default) {
                                                    delay(50 - durationMs)
                                                    actionToRelease?.release()
                                                }
                                            } else {
                                                track.activeAction?.release()
                                            }
                                        } else {
                                            // Released before 50ms without swiping — fire quick tap pulse (60ms)
                                            val tapMapping = activeMode.mappings.find {
                                                it.controlId == track.controlId && it.gesture == GestureType.TAP
                                            }
                                            val tapAction = tapMapping?.action
                                                ?: MappingAction.ButtonPress(
                                                    buttonBounds.keys.find { it.id == track.controlId }?.key
                                                        ?: return@forEach
                                                )
                                            val active = mappingEngine.startAction(
                                                tapAction, activeMode, viewModel.transport
                                            )
                                            scope.launch(Dispatchers.Default) {
                                                delay(60)
                                                active.release()
                                            }
                                        }
                                        return@forEach
                                    }
                                }

                                // Camera look (right stick) - unclaimed touches
                                if (cameraPointer == null && change.pressed
                                    && !controlPointers.contains(change.id)
                                    && !pointerTracks.containsKey(change.id)
                                ) {
                                    cameraPointer = change.id
                                    lastPos = change.position
                                }

                                if (change.id == cameraPointer && change.pressed) {
                                    val delta = change.position - lastPos
                                    lastPos = change.position

                                    currentVelocityX += delta.x * sensitivity
                                    currentVelocityY -= delta.y * sensitivity

                                    currentVelocityX = currentVelocityX.coerceIn(-1f, 1f)
                                    currentVelocityY = currentVelocityY.coerceIn(-1f, 1f)

                                    viewModel.transport?.setRightAxis(
                                        currentVelocityX,
                                        currentVelocityY
                                    )
                                }

                                if (change.id == cameraPointer && !change.pressed) {
                                    cameraPointer = null
                                    currentVelocityX = 0f
                                    currentVelocityY = 0f
                                    viewModel.transport?.setRightAxis(0f, 0f)
                                }
                            }
                        }
                    }
                }
        ) {
            if (showLatencyIndicator) LatencyIndicator(
                viewModel,
                modifier = Modifier.align(Alignment.TopStart)
            )

            // Live gyro status & 1-tap recenter badge
            if (!isEditMode && currentProfile.gyro.enabled) {
                GyroHudBadge(
                    target = currentProfile.gyro.target,
                    lockY = currentProfile.gyro.lockY,
                    axis = gyroAxis,
                    sensorAvailable = gyroSensorAvailable,
                    onRecenter = {
                        UiHaptics.tick(force = true)
                        gyroController.recenter()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                )
            }

            // Mode guide / legend overlay
            if (!isEditMode && !activeMode.guideText.isNullOrBlank()) {
                ModeGuideOverlay(
                    guideText = activeMode.guideText,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 28.dp, start = 16.dp)
                )
            }

            // Mode indicator — tap to open mode switch panel
            if (!isEditMode && currentProfile.modes.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 16.dp)
                        .background(Color(0xCC000000), WireShape)
                        .border(1.dp, hudColors.accent, WireShape)
                        .wireClickable { showModeSwitchPanel = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    WireText(
                        text = "▾ ${activeMode.name.uppercase()}",
                        color = hudColors.accent,
                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            currentProfile.layout.elements.forEach { element ->
                when (element) {
                    is ButtonElement -> GamepadButton(
                        modifier = Modifier,
                        button = element,
                        screenWidth = maxWidth,
                        screenHeight = maxHeight,
                        buttonBounds = buttonBounds,
                        isPressed = pointerTracks.values.any { it.controlId == element.id },
                        isEditMode = isEditMode,
                        isSelected = selectedElementId == element.id,
                        buttonStyle = buttonStyle,
                        onSelect = { selectedElementId = element.id },
                        onUpdate = { updated ->
                            currentProfile = currentProfile.updateElement(updated.id) { updated }
                        }
                    )

                    is AnalogStickElement -> AnalogStick(
                        dpad = element,
                        transport = viewModel.transport,
                        screenWidth = maxWidth,
                        screenHeight = maxHeight,
                        controlPointers = controlPointers,
                        isEditMode = isEditMode,
                        isSelected = selectedElementId == element.id,
                        onSelect = { selectedElementId = element.id },
                        onUpdate = { updated ->
                            currentProfile = currentProfile.updateElement(updated.id) { updated }
                        },
                        onActiveChange = { isLeftStickHeld = it },
                    )

                    is DpadElement -> DpadButtons(
                        dpad = element,
                        screenWidth = maxWidth,
                        screenHeight = maxHeight,
                        buttonBounds = buttonBounds,
                        pressedControlIds = pointerTracks.values.map { it.controlId }.toSet(),
                        isEditMode = isEditMode,
                        isSelected = selectedElementId == element.id,
                        onSelect = { selectedElementId = element.id },
                        onUpdate = { updated ->
                            currentProfile = currentProfile.updateElement(updated.id) { updated }
                        }
                    )
                }
            }

            if (isEditMode) {
                EditPanel(
                    element = selectedElement,
                    allElements = currentProfile.layout.elements,
                    onUpdate = { updated ->
                        currentProfile = currentProfile.updateElement(updated.id) { updated }
                    },
                    onUpdateAll = { size, opacity, enabled ->
                        var temp = currentProfile
                        currentProfile.layout.elements.forEach { el ->
                            val updated = when (el) {
                                is ButtonElement -> el.copy(
                                    size = size ?: el.size,
                                    opacity = opacity ?: el.opacity,
                                    enabled = enabled ?: el.enabled
                                )
                                is AnalogStickElement -> el.copy(
                                    size = size ?: el.size,
                                    opacity = opacity ?: el.opacity,
                                    enabled = enabled ?: el.enabled
                                )
                                is DpadElement -> el.copy(
                                    size = size ?: el.size,
                                    opacity = opacity ?: el.opacity,
                                    enabled = enabled ?: el.enabled
                                )
                            }
                            temp = temp.updateElement(updated.id) { updated }
                        }
                        currentProfile = temp
                    },
                    onReset = {
                        AlertDialogQueue.show(
                            AppDialog.Message(
                                title = "Reset Button: ${selectedElement?.id ?: "All"}",
                                message = "Are you sure you want to reset this button?",
                                onConfirm = {
                                    if (selectedElementId != null) {
                                        val defaultElement =
                                            defaultProfile.layout.elements.firstOrNull { it.id == selectedElementId }
                                        if (defaultElement != null) {
                                            currentProfile = currentProfile.updateElement(selectedElementId!!) { defaultElement }
                                        }
                                    } else {
                                        currentProfile = currentProfile.copy(layout = defaultProfile.layout)
                                    }
                                }
                            )
                        )
                    },
                    maxPanelHeight = maxHeight - 24.dp,
                    buttonStyle = buttonStyle,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Mode switch panel overlay
        if (!isEditMode) {
            ModeSwitchPanel(
                isVisible = showModeSwitchPanel,
                modes = currentProfile.modes,
                activeModeId = activeModeId,
                onModeSelected = { modeId -> activeModeId = modeId },
                onDismiss = { showModeSwitchPanel = false }
            )
        }
    }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GamepadButton(
    modifier: Modifier,
    button: ButtonElement,
    screenWidth: Dp,
    screenHeight: Dp,
    buttonBounds: MutableMap<ButtonElement, Rect>,
    isPressed: Boolean = false,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (ButtonElement) -> Unit,
    isEditMode: Boolean,
    buttonStyle: ButtonStyle = ButtonStyle.XBOX,
) {
    val density = LocalDensity.current

    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeightPx = with(density) { screenHeight.toPx() }

    val latestButton by rememberUpdatedState(button)

    var localX by remember(button.id) {
        mutableFloatStateOf(button.x)
    }

    var localY by remember(button.id) {
        mutableFloatStateOf(button.y)
    }

    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(button.x, button.y) {
        if (!isDragging) {
            localX = button.x
            localY = button.y
        }
    }

    val isRect = button.shape == ButtonShape.RECTANGLE
    val scaleX = if (isRect) button.widthScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE) else 1f
    val scaleY = if (isRect) button.heightScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE) else 1f

    val baseSizeDp = screenWidth * button.size
    val baseSizePx = screenWidthPx * button.size
    val widthDp = baseSizeDp * scaleX
    val heightDp = baseSizeDp * scaleY
    val widthPx = baseSizePx * scaleX
    val heightPx = baseSizePx * scaleY

    val halfNormX = if (screenWidthPx > 0f) (widthPx / 2f / screenWidthPx).coerceAtMost(0.5f) else 0f
    val halfNormY = if (screenHeightPx > 0f) (heightPx / 2f / screenHeightPx).coerceAtMost(0.5f) else 0f
    val renderX = localX.coerceIn(halfNormX, 1f - halfNormX)
    val renderY = localY.coerceIn(halfNormY, 1f - halfNormY)

    val xPx = screenWidthPx * renderX - widthPx / 2f
    val yPx = screenHeightPx * renderY - heightPx / 2f

    val newBounds = Rect(
        xPx,
        yPx,
        xPx + widthPx,
        yPx + heightPx
    )
    SideEffect {
        buttonBounds.keys.removeAll { it.id == button.id && it != button }
        buttonBounds[button] = newBounds
    }

    val buttonShape = if (isRect) WireShape else CircleShape
    val hudColors = WireTheme.colors
    val strokeColor = when {
        !button.enabled -> Color.White.copy(alpha = 0.2f)
        isSelected -> hudColors.accent
        isPressed -> hudColors.accent
        else -> hudColors.lineStrong
    }
    val fillColor = when {
        !button.enabled -> Color.Transparent
        isPressed -> hudColors.accentDim
        else -> Color.Black.copy(alpha = 0.55f)
    }
    val labelColor = when {
        !button.enabled -> Color.White.copy(alpha = 0.3f)
        isPressed || isSelected -> hudColors.accent
        else -> hudColors.textPrimary
    }

    Box(
        modifier = modifier
            .offset(
                x = screenWidth * renderX - widthDp / 2,
                y = screenHeight * renderY - heightDp / 2
            )
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                alpha = button.opacity
            }
            .then(
                if (isSelected) {
                    Modifier.cornerBrackets(color = hudColors.accent, length = 7.dp, strokeWidth = 1.5.dp)
                } else Modifier
            )
            .background(fillColor, buttonShape)
            .border(
                width = when {
                    isSelected -> 2.dp
                    isPressed -> 2.dp
                    !button.enabled -> 1.dp
                    else -> 1.5.dp
                },
                color = strokeColor,
                shape = buttonShape
            )
            .visible(if (!isEditMode) button.enabled else true)
            .pointerInput(isEditMode) {
                if (!isEditMode) return@pointerInput

                detectTapGestures(
                    onTap = {
                        onSelect()
                    }
                )
            }
            .pointerInput(isEditMode, button.enabled, halfNormX, halfNormY) {
                if (!isEditMode || !button.enabled) return@pointerInput

                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        onSelect()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        localX = (localX + dragAmount.x / screenWidthPx).coerceIn(halfNormX, 1f - halfNormX)
                        localY = (localY + dragAmount.y / screenHeightPx).coerceIn(halfNormY, 1f - halfNormY)
                    },

                    onDragEnd = {
                        isDragging = false
                        onUpdate(
                            latestButton.copy(
                                x = localX,
                                y = localY
                            )
                        )
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle inner hairline frame for hardware-instrument depth
        Box(
            modifier = if (isRect) {
                Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .border(
                        width = 0.5.dp,
                        color = strokeColor.copy(alpha = if (isPressed) 0.6f else 0.25f),
                        shape = WireShape,
                    )
            } else {
                Modifier
                    .fillMaxSize(0.84f)
                    .border(
                        width = 0.5.dp,
                        color = strokeColor.copy(alpha = if (isPressed) 0.6f else 0.25f),
                        shape = CircleShape,
                    )
            }
        )
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = if (button.enabled) 1f else 0.4f
            }
        ) {
            val customLabel = button.label
            if (!customLabel.isNullOrBlank()) {
                CustomGamepadButtonLabel(customLabel, widthDp, labelColor)
            } else {
                GamepadButtonLabel(button.key.name, labelColor, buttonStyle)
            }
        }
    }
}

@Composable
private fun CustomGamepadButtonLabel(
    label: String,
    buttonSize: Dp,
    color: Color = WireTheme.colors.textPrimary,
) {
    BasicText(
        text = label.uppercase(),
        style = WireTheme.type.label.copy(
            color = color,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = CUSTOM_LABEL_MIN_FONT_SIZE,
            maxFontSize = CUSTOM_LABEL_MAX_FONT_SIZE,
            stepSize = 0.5.sp
        ),
        modifier = Modifier.padding(horizontal = buttonSize * 0.14f)
    )
}

private val CUSTOM_LABEL_MIN_FONT_SIZE = 6.sp
private val CUSTOM_LABEL_MAX_FONT_SIZE = 15.sp


@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AnalogStick(
    dpad: AnalogStickElement,
    transport: TransportManager?,
    screenWidth: Dp,
    screenHeight: Dp,
    controlPointers: MutableSet<PointerId>,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onSelect: () -> Unit = {},
    onUpdate: (AnalogStickElement) -> Unit = {},
    onActiveChange: (Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeightPx = with(density) { screenHeight.toPx() }

    val sizeDp = screenWidth * dpad.size
    val sizePx = screenWidthPx * dpad.size
    val radius = sizePx / 2f

    val latestDpad by rememberUpdatedState(dpad)

    var localX by remember(dpad.id) { mutableFloatStateOf(dpad.x) }
    var localY by remember(dpad.id) { mutableFloatStateOf(dpad.y) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(dpad.x, dpad.y) {
        if (!isDragging) {
            localX = dpad.x
            localY = dpad.y
        }
    }

    var knobNormalized by remember { mutableStateOf(Offset.Zero) }
    var activePointer by remember { mutableStateOf<PointerId?>(null) }

    val hudColors = WireTheme.colors
    val halfNormX = if (screenWidthPx > 0f) (sizePx / 2f / screenWidthPx).coerceAtMost(0.5f) else 0f
    val halfNormY = if (screenHeightPx > 0f) (sizePx / 2f / screenHeightPx).coerceAtMost(0.5f) else 0f
    val renderX = localX.coerceIn(halfNormX, 1f - halfNormX)
    val renderY = localY.coerceIn(halfNormY, 1f - halfNormY)

    Box(
        modifier = Modifier
            .offset(
                x = screenWidth * renderX - sizeDp / 2,
                y = screenHeight * renderY - sizeDp / 2
            )
            .size(sizeDp)
            .graphicsLayer { alpha = dpad.opacity }
            .then(
                if (isSelected) {
                    Modifier.cornerBrackets(color = hudColors.accent, length = 9.dp, strokeWidth = 1.5.dp)
                } else Modifier
            )
            .background(Color.Transparent, CircleShape)
            .border(
                width = when {
                    isSelected -> 2.dp
                    !dpad.enabled -> 1.dp
                    else -> 0.dp
                },
                color = when {
                    isSelected -> hudColors.accent
                    !dpad.enabled -> Color.White.copy(alpha = 0.25f)
                    else -> Color.Transparent
                },
                shape = CircleShape
            )
            .visible(if (!isEditMode) dpad.enabled else true)
            .pointerInput(isEditMode) {
                if (!isEditMode) return@pointerInput
                detectTapGestures(
                    onTap = { onSelect() }
                )
            }
            .pointerInput(isEditMode, dpad.enabled, halfNormX, halfNormY) {
                if (!isEditMode || !dpad.enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        onSelect()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        localX = (localX + dragAmount.x / screenWidthPx).coerceIn(halfNormX, 1f - halfNormX)
                        localY = (localY + dragAmount.y / screenHeightPx).coerceIn(halfNormY, 1f - halfNormY)
                    },
                    onDragEnd = {
                        isDragging = false
                        onUpdate(
                            latestDpad.copy(
                                x = localX,
                                y = localY
                            )
                        )
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
            .pointerInput(radius) {
                if (isEditMode) return@pointerInput
                awaitPointerEventScope {
                    var edgeHapticsArmed = true
                    while (true) {
                        val event = awaitPointerEvent()

                        event.changes.forEach { change ->
                            if (change.pressed && activePointer == null) {
                                activePointer = change.id
                                controlPointers.add(change.id)
                                onActiveChange(true)
                                edgeHapticsArmed = true
                                UiHaptics.tick()
                            }

                            if (change.id == activePointer && change.pressed) {
                                val center = Offset(radius, radius)
                                val delta = change.position - center

                                val dist = delta.getDistance()
                                val clamped =
                                    if (dist > radius) delta * (radius / dist)
                                    else delta

                                if (dist > radius && edgeHapticsArmed) {
                                    edgeHapticsArmed = false
                                    UiHaptics.tick(force = true)
                                } else if (dist <= radius) {
                                    edgeHapticsArmed = true
                                }

                                val nx = if (radius > 0f) (clamped.x / radius).coerceIn(-1f, 1f) else 0f
                                val nyDown = if (radius > 0f) (clamped.y / radius).coerceIn(-1f, 1f) else 0f
                                knobNormalized = Offset(nx, nyDown)

                                transport?.setLeftAxis(nx, -nyDown)
                            }

                            if (change.id == activePointer && change.changedToUp()) {
                                activePointer = null
                                controlPointers.remove(change.id)
                                onActiveChange(false)
                                knobNormalized = Offset.Zero
                                edgeHapticsArmed = true

                                transport?.setLeftAxis(0f, 0f)
                            }
                        }
                    }
                }
            }
    ) {
        AnalogStickVisual(
            knobNormalized = knobNormalized,
            stickSize = sizeDp,
            isActive = activePointer != null,
        )
    }
}

@Composable
private fun AnalogStickVisual(
    knobNormalized: Offset,
    stickSize: Dp,
    isActive: Boolean,
) {
    val hudColors = WireTheme.colors
    val density = LocalDensity.current
    val ringColor = if (isActive) hudColors.accent else hudColors.lineStrong
    val outerStrokeDp = if (isActive) 1.8.dp else 1.2.dp
    val thumbSizeDp = (stickSize * 0.28f).coerceIn(16.dp, 32.dp)
    val dotSizeDp = (thumbSizeDp * 0.18f).coerceIn(3.dp, 5.dp)

    val stickRadiusPx = with(density) { (stickSize / 2f).toPx() }
    val thumbRadiusPx = with(density) { (thumbSizeDp / 2f).toPx() }
    val outerStrokePx = with(density) { outerStrokeDp.toPx() }
    val maxTravelPx = (stickRadiusPx - thumbRadiusPx - outerStrokePx - with(density) { 1.dp.toPx() })
        .coerceAtLeast(0f)

    // Keep the puck and its center dot strictly inside the outer border ring at full X/Y deflection
    val puckOffsetX = knobNormalized.x * maxTravelPx
    val puckOffsetY = knobNormalized.y * maxTravelPx

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Precision crosshair & concentric reticle rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val sw = outerStrokeDp.toPx()

            // Outer ring
            drawCircle(
                color = ringColor.copy(alpha = if (isActive) 0.95f else 0.7f),
                radius = (r - sw / 2f).coerceAtLeast(0f),
                center = center,
                style = Stroke(width = sw),
            )
            // Inner deadzone ring
            drawCircle(
                color = ringColor.copy(alpha = 0.22f),
                radius = r * 0.42f,
                center = center,
                style = Stroke(width = 0.8.dp.toPx()),
            )
            // Hairline crosshair lines
            drawLine(
                color = ringColor.copy(alpha = 0.20f),
                start = Offset(center.x - r * 0.82f, center.y),
                end = Offset(center.x + r * 0.82f, center.y),
                strokeWidth = 0.8.dp.toPx(),
            )
            drawLine(
                color = ringColor.copy(alpha = 0.20f),
                start = Offset(center.x, center.y - r * 0.82f),
                end = Offset(center.x, center.y + r * 0.82f),
                strokeWidth = 0.8.dp.toPx(),
            )
        }

        // Thumb puck (stays cleanly inside the outer reticle border)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        puckOffsetX.roundToInt(),
                        puckOffsetY.roundToInt()
                    )
                }
                .size(thumbSizeDp)
                .background(
                    if (isActive) hudColors.accentDim else Color.Black.copy(alpha = 0.7f),
                    CircleShape,
                )
                .border(
                    width = if (isActive) 2.dp else 1.5.dp,
                    color = if (isActive) hudColors.accent else hudColors.lineStrong,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(dotSizeDp)
                    .background(
                        if (isActive) hudColors.accent else hudColors.lineStrong,
                        CircleShape,
                    )
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DpadButtons(
    dpad: DpadElement,
    screenWidth: Dp,
    screenHeight: Dp,
    buttonBounds: MutableMap<ButtonElement, Rect>,
    pressedControlIds: Set<String>,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onSelect: () -> Unit = {},
    onUpdate: (DpadElement) -> Unit = {}
) {
    val density = LocalDensity.current
    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeightPx = with(density) { screenHeight.toPx() }

    val latestDpad by rememberUpdatedState(dpad)

    var localX by remember(dpad.id) { mutableFloatStateOf(dpad.x) }
    var localY by remember(dpad.id) { mutableFloatStateOf(dpad.y) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(dpad.x, dpad.y) {
        if (!isDragging) {
            localX = dpad.x
            localY = dpad.y
        }
    }

    val sizeDp = screenWidth * dpad.size
    val sizePx = screenWidthPx * dpad.size

    val halfNormX = if (screenWidthPx > 0f) (sizePx / 2f / screenWidthPx).coerceAtMost(0.5f) else 0f
    val halfNormY = if (screenHeightPx > 0f) (sizePx / 2f / screenHeightPx).coerceAtMost(0.5f) else 0f
    val renderX = localX.coerceIn(halfNormX, 1f - halfNormX)
    val renderY = localY.coerceIn(halfNormY, 1f - halfNormY)

    val aspectRatio = if (screenHeightPx > 0) screenWidthPx / screenHeightPx else 1f
    val visualCenterFraction = 0.29f // maps to 0.21 / 0.79 inside the container
    val visualSubFraction = 0.28f    // outer edge at 0.07/0.93, inner edge at 0.35/0.65 (no overlap)
    val dx = dpad.size * visualCenterFraction
    val dy = dx * aspectRatio
    val hitSize = dpad.size * 0.32f

    val subButtons = remember(renderX, renderY, dpad.size, dpad.opacity, dpad.enabled, aspectRatio) {
        listOf(
            ButtonElement(id = "${dpad.id}_up", x = renderX, y = renderY - dy, size = hitSize, opacity = dpad.opacity, enabled = dpad.enabled, key = GamepadKey.DPAD_UP),
            ButtonElement(id = "${dpad.id}_down", x = renderX, y = renderY + dy, size = hitSize, opacity = dpad.opacity, enabled = dpad.enabled, key = GamepadKey.DPAD_DOWN),
            ButtonElement(id = "${dpad.id}_left", x = renderX - dx, y = renderY, size = hitSize, opacity = dpad.opacity, enabled = dpad.enabled, key = GamepadKey.DPAD_LEFT),
            ButtonElement(id = "${dpad.id}_right", x = renderX + dx, y = renderY, size = hitSize, opacity = dpad.opacity, enabled = dpad.enabled, key = GamepadKey.DPAD_RIGHT)
        )
    }

    subButtons.forEach { btn ->
        val subSizePx = screenWidthPx * btn.size
        val subXPx = screenWidthPx * btn.x - subSizePx / 2f
        val subYPx = screenHeightPx * btn.y - subSizePx / 2f
        buttonBounds[btn] = Rect(
            subXPx,
            subYPx,
            subXPx + subSizePx,
            subYPx + subSizePx
        )
    }

    val subSizeDp = sizeDp * visualSubFraction

    val hudColors = WireTheme.colors

    Box(
        modifier = Modifier
            .offset(
                x = screenWidth * renderX - sizeDp / 2,
                y = screenHeight * renderY - sizeDp / 2
            )
            .size(sizeDp)
            .graphicsLayer { alpha = dpad.opacity }
            .then(
                if (isSelected) {
                    Modifier.cornerBrackets(color = hudColors.accent, length = 9.dp, strokeWidth = 1.5.dp)
                } else Modifier
            )
            .background(Color.Transparent)
            .border(
                width = when {
                    isSelected -> 2.dp
                    !dpad.enabled -> 1.dp
                    else -> 0.dp
                },
                color = when {
                    isSelected -> hudColors.accent
                    !dpad.enabled -> Color.White.copy(alpha = 0.25f)
                    else -> Color.Transparent
                },
                shape = CircleShape
            )
            .visible(if (!isEditMode) dpad.enabled else true)
            .pointerInput(isEditMode) {
                if (!isEditMode) return@pointerInput
                detectTapGestures(onTap = { onSelect() })
            }
            .pointerInput(isEditMode, dpad.enabled, halfNormX, halfNormY) {
                if (!isEditMode || !dpad.enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        onSelect()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        localX = (localX + dragAmount.x / screenWidthPx).coerceIn(halfNormX, 1f - halfNormX)
                        localY = (localY + dragAmount.y / screenHeightPx).coerceIn(halfNormY, 1f - halfNormY)
                    },
                    onDragEnd = {
                        isDragging = false
                        onUpdate(latestDpad.copy(x = localX, y = localY))
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        // Subtle center reticle cleanly inside the open gap between directional buttons
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val arm = size.minDimension * 0.09f
            drawLine(
                color = hudColors.lineStrong.copy(alpha = 0.28f),
                start = Offset(c.x - arm, c.y),
                end = Offset(c.x + arm, c.y),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = hudColors.lineStrong.copy(alpha = 0.28f),
                start = Offset(c.x, c.y - arm),
                end = Offset(c.x, c.y + arm),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(
                color = hudColors.accent.copy(alpha = 0.55f),
                radius = 1.5.dp.toPx(),
                center = c,
            )
        }

        subButtons.forEach { btn ->
            val isPressed = btn.id in pressedControlIds

            val relOffsetX = when (btn.key) {
                GamepadKey.DPAD_LEFT -> sizeDp * 0.21f - subSizeDp / 2
                GamepadKey.DPAD_RIGHT -> sizeDp * 0.79f - subSizeDp / 2
                else -> sizeDp / 2 - subSizeDp / 2
            }
            val relOffsetY = when (btn.key) {
                GamepadKey.DPAD_UP -> sizeDp * 0.21f - subSizeDp / 2
                GamepadKey.DPAD_DOWN -> sizeDp * 0.79f - subSizeDp / 2
                else -> sizeDp / 2 - subSizeDp / 2
            }

            Box(
                modifier = Modifier
                    .offset(x = relOffsetX, y = relOffsetY)
                    .size(subSizeDp)
                    .background(
                        if (isPressed) hudColors.accentDim else Color.Transparent,
                        WireShape,
                    )
                    .border(
                        width = if (isPressed) 1.dp else 0.75.dp,
                        color = if (isPressed) hudColors.accent else hudColors.lineStrong.copy(alpha = 0.28f),
                        shape = WireShape,
                    ),
                contentAlignment = Alignment.Center
            ) {
                WireIcon(
                    painter = painterResource(R.drawable.ic_dpad_chevron),
                    contentDescription = btn.key.name,
                    modifier = Modifier
                        .size(subSizeDp * 0.68f)
                        .rotate(
                            when (btn.key) {
                                GamepadKey.DPAD_DOWN -> 0f
                                GamepadKey.DPAD_LEFT -> 90f
                                GamepadKey.DPAD_UP -> 180f
                                GamepadKey.DPAD_RIGHT -> 270f
                                else -> 0f
                            }
                        ),
                    tint = if (isPressed) hudColors.accent else hudColors.lineStrong
                )
            }
        }
    }
}

@Composable
fun EditPanel(
    element: ControllerElement?,
    allElements: List<ControllerElement>,
    onUpdate: (ControllerElement) -> Unit,
    onUpdateAll: (size: Float?, opacity: Float?, enabled: Boolean?) -> Unit,
    onReset: () -> Unit,
    maxPanelHeight: Dp = 320.dp,
    buttonStyle: ButtonStyle = ButtonStyle.XBOX,
    modifier: Modifier = Modifier
) {
    val hudColors = WireTheme.colors
    var offsetX by remember {
        mutableFloatStateOf(40f)
    }

    var offsetY by remember {
        mutableFloatStateOf(-40f)
    }

    val isAllSelected = element == null
    val referenceElement = element ?: allElements.firstOrNull()

    val currentSize = referenceElement?.size ?: 0.15f
    val currentOpacity = referenceElement?.opacity ?: 0.5f
    val currentEnabled = referenceElement?.enabled ?: true
    val rectButton = if (element is ButtonElement && element.shape == ButtonShape.RECTANGLE) element else null

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    offsetX.roundToInt(),
                    offsetY.roundToInt()
                )
            }
            .width(272.dp)
            .background(Color(0xF5000000), WireShape)
            .border(1.dp, hudColors.lineStrong, WireShape)
            .cornerBrackets(color = hudColors.accent, length = 8.dp, strokeWidth = 1.5.dp)
    ) {

        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hudColors.accentDim.copy(alpha = 0.45f))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()

                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(hudColors.accent)
                )
                Spacer(Modifier.width(8.dp))
                WireText(
                    text = (element?.id ?: "ALL ELEMENTS").uppercase(),
                    color = hudColors.textPrimary,
                    style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )

                WireIconButton(
                    onClick = onReset,
                    borderColor = hudColors.line,
                    modifier = Modifier.size(30.dp),
                ) {
                    WireIcon(
                        painterResource(R.drawable.ic_refresh),
                        contentDescription = "Reset Customizations",
                        tint = hudColors.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Spacer(Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .border(1.dp, hudColors.line, WireShape),
                    contentAlignment = Alignment.Center
                ) {
                    WireText(
                        "≡",
                        style = WireTheme.type.mono,
                        color = hudColors.textSecondary,
                    )
                }
            }

            WireDivider(color = hudColors.line)

            Column(
                modifier = Modifier
                    .heightIn(max = (maxPanelHeight - 52.dp).coerceAtLeast(160.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (element is ButtonElement) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        WireText(
                            text = "SHAPE",
                            style = WireTheme.type.labelSmall,
                            color = hudColors.textSecondary,
                        )
                        WireSegmentedControl(
                            options = listOf("Circle", "Rect"),
                            selectedIndex = if (element.shape == ButtonShape.RECTANGLE) 1 else 0,
                            onSelect = { idx ->
                                val newShape = if (idx == 1) ButtonShape.RECTANGLE else ButtonShape.CIRCLE
                                onUpdate(element.copy(shape = newShape))
                            },
                        )
                    }
                }

                // Normal uniform X & Y scaling (always available)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        WireText(
                            text = if (rectButton != null) "SIZE (X & Y)" else "SIZE",
                            style = WireTheme.type.labelSmall,
                            color = hudColors.textSecondary,
                        )
                        WireText(
                            text = "${(currentSize * 100).roundToInt()}%",
                            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = hudColors.accent,
                        )
                    }
                    WireSlider(
                        value = currentSize,
                        onValueChange = { value ->
                            if (isAllSelected) {
                                onUpdateAll(value, null, null)
                            } else {
                                element.let {
                                    when (it) {
                                        is ButtonElement -> onUpdate(it.copy(size = value))
                                        is AnalogStickElement -> onUpdate(it.copy(size = value))
                                        is DpadElement -> onUpdate(it.copy(size = value))
                                    }
                                }
                            }
                        },
                        valueRange = 0.05f..0.3f,
                        accentColor = hudColors.accent,
                    )
                }

                // Independent X and Y scaling for rectangular buttons
                if (rectButton != null) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WireText(
                                text = "SCALE X (WIDTH)",
                                style = WireTheme.type.labelSmall,
                                color = hudColors.textSecondary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (rectButton.widthScale != 1.0f || rectButton.heightScale != 1.0f) {
                                    WireText(
                                        text = "[1:1]",
                                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = hudColors.textSecondary,
                                        modifier = Modifier.wireClickable {
                                            onUpdate(rectButton.copy(widthScale = 1.0f, heightScale = 1.0f))
                                        },
                                    )
                                }
                                WireText(
                                    text = String.format("%.2f×", rectButton.widthScale),
                                    style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = hudColors.accent,
                                )
                            }
                        }
                        WireSlider(
                            value = rectButton.widthScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE),
                            onValueChange = { value ->
                                onUpdate(rectButton.copy(widthScale = value))
                            },
                            valueRange = MIN_BUTTON_AXIS_SCALE..MAX_BUTTON_AXIS_SCALE,
                            accentColor = hudColors.accent,
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            WireText(
                                text = "SCALE Y (HEIGHT)",
                                style = WireTheme.type.labelSmall,
                                color = hudColors.textSecondary,
                            )
                            WireText(
                                text = String.format("%.2f×", rectButton.heightScale),
                                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = hudColors.accent,
                            )
                        }
                        WireSlider(
                            value = rectButton.heightScale.coerceIn(MIN_BUTTON_AXIS_SCALE, MAX_BUTTON_AXIS_SCALE),
                            onValueChange = { value ->
                                onUpdate(rectButton.copy(heightScale = value))
                            },
                            valueRange = MIN_BUTTON_AXIS_SCALE..MAX_BUTTON_AXIS_SCALE,
                            accentColor = hudColors.accent,
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        WireText(
                            text = "OPACITY",
                            style = WireTheme.type.labelSmall,
                            color = hudColors.textSecondary,
                        )
                        WireText(
                            text = "${(currentOpacity * 100).roundToInt()}%",
                            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = hudColors.accent,
                        )
                    }
                    WireSlider(
                        value = currentOpacity,
                        onValueChange = { value ->
                            if (isAllSelected) {
                                onUpdateAll(null, value, null)
                            } else {
                                element.let {
                                    when (it) {
                                        is ButtonElement -> onUpdate(it.copy(opacity = value))
                                        is AnalogStickElement -> onUpdate(it.copy(opacity = value))
                                        is DpadElement -> onUpdate(it.copy(opacity = value))
                                    }
                                }
                            }
                        },
                        valueRange = 0.1f..1f,
                        accentColor = hudColors.accent,
                    )
                }

                if (element is ButtonElement) {
                    WireTextField(
                        value = element.label.orEmpty(),
                        onValueChange = { raw ->
                            val cleaned = raw
                                .replace('\n', ' ')
                                .replace('\r', ' ')
                                .take(MAX_BUTTON_LABEL_LENGTH)
                            onUpdate(element.copy(label = cleaned.ifBlank { null }))
                        },
                        label = "Custom Label",
                        placeholder = element.key.displayLabel(buttonStyle),
                        supportingText = "${element.label.orEmpty().length}/$MAX_BUTTON_LABEL_LENGTH",
                        singleLine = true,
                        borderColor = hudColors.line,
                        focusedBorderColor = hudColors.accent,
                    )
                }

                WireDivider(color = hudColors.lineSubtle)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WireText(
                        text = "ENABLED",
                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = hudColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    WireSwitch(
                        checked = currentEnabled,
                        onCheckedChange = { enabled ->
                            if (isAllSelected) {
                                onUpdateAll(null, null, enabled)
                            } else {
                                element.let {
                                    when (it) {
                                        is ButtonElement -> onUpdate(it.copy(enabled = enabled))
                                        is AnalogStickElement -> onUpdate(it.copy(enabled = enabled))
                                        is DpadElement -> onUpdate(it.copy(enabled = enabled))
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}


@Composable
fun FullScreen() {
    val context = LocalContext.current
    val activity = context as Activity
    val window = activity.window
    val controller = remember {
        WindowCompat.getInsetsController(window, window.decorView)
    }

    DisposableEffect(Unit) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
fun GamepadButtonLabel(
    keyName: String,
    tint: Color = WireTheme.colors.textPrimary,
    buttonStyle: ButtonStyle = ButtonStyle.XBOX,
) {
    val isPs = buttonStyle == ButtonStyle.PLAYSTATION
    when (keyName) {
        "A" -> if (isPs) {
            PlayStationSymbol(PsFaceSymbol.CROSS, tint = tint, size = 20.dp, strokeWidth = 2.dp)
        } else {
            WireText("A", style = labelStyle(), color = tint)
        }
        "B" -> if (isPs) {
            PlayStationSymbol(PsFaceSymbol.CIRCLE, tint = tint, size = 20.dp, strokeWidth = 2.dp)
        } else {
            WireText("B", style = labelStyle(), color = tint)
        }
        "X" -> if (isPs) {
            PlayStationSymbol(PsFaceSymbol.SQUARE, tint = tint, size = 18.dp, strokeWidth = 2.dp)
        } else {
            WireText("X", style = labelStyle(), color = tint)
        }
        "Y" -> if (isPs) {
            PlayStationSymbol(PsFaceSymbol.TRIANGLE, tint = tint, size = 20.dp, strokeWidth = 2.dp)
        } else {
            WireText("Y", style = labelStyle(), color = tint)
        }

        "DPAD_UP" -> WireIcon(
            painter = painterResource(R.drawable.ic_dpad_chevron),
            tint = tint,
            contentDescription = "D-Pad Up",
            modifier = Modifier.size(16.dp).rotate(180f)
        )
        "DPAD_DOWN" -> WireIcon(
            painter = painterResource(R.drawable.ic_dpad_chevron),
            tint = tint,
            contentDescription = "D-Pad Down",
            modifier = Modifier.size(16.dp)
        )
        "DPAD_LEFT" -> WireIcon(
            painter = painterResource(R.drawable.ic_dpad_chevron),
            tint = tint,
            contentDescription = "D-Pad Left",
            modifier = Modifier.size(16.dp).rotate(90f)
        )
        "DPAD_RIGHT" -> WireIcon(
            painter = painterResource(R.drawable.ic_dpad_chevron),
            tint = tint,
            contentDescription = "D-Pad Right",
            modifier = Modifier.size(16.dp).rotate(270f)
        )

        "LB" -> WireText(if (isPs) "L1" else "LB", style = smallLabelStyle(), color = tint)
        "RB" -> WireText(if (isPs) "R1" else "RB", style = smallLabelStyle(), color = tint)
        "LT" -> WireText(if (isPs) "L2" else "LT", style = smallLabelStyle(), color = tint)
        "RT" -> WireText(if (isPs) "R2" else "RT", style = smallLabelStyle(), color = tint)

        "START", "MENU" -> if (isPs) {
            WireText("OPT", style = smallLabelStyle(), color = tint)
        } else {
            WireIcon(
                painter = painterResource(R.drawable.ic_menu),
                tint = tint,
                contentDescription = "Menu",
                modifier = Modifier.size(20.dp),
            )
        }

        "SELECT", "VIEW" -> if (isPs) {
            WireText("SHR", style = smallLabelStyle(), color = tint)
        } else {
            WireIcon(
                painter = painterResource(R.drawable.ic_view),
                tint = tint,
                contentDescription = "View",
                modifier = Modifier.size(20.dp),
            )
        }

        else -> WireText(keyName, style = smallLabelStyle(), color = tint)
    }
}

@Composable
private fun LatencyIndicator(viewModel: GPEmulationViewModel, modifier: Modifier = Modifier) {
    val lastLatency by viewModel.lastLatency.collectAsState()
    val hudColors = WireTheme.colors
    if (lastLatency != null) {
        Row(
            modifier = modifier
                .padding(start = 16.dp, top = 10.dp)
                .background(Color(0xCC000000), WireShape)
                .border(1.dp, hudColors.line, WireShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(hudColors.accent)
            )
            WireText(
                text = String.format("%.1f MS", lastLatency),
                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = hudColors.accent,
            )
        }
    }
}

@Composable
private fun GyroHudBadge(
    target: GyroTarget,
    lockY: Boolean,
    axis: Offset,
    sensorAvailable: Boolean,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hudColors = WireTheme.colors
    val borderColor = if (sensorAvailable) hudColors.line else hudColors.danger
    val targetLabel = if (target == GyroTarget.LEFT_STICK) "L" else "R"
    val modeSuffix = if (lockY) " · X" else ""

    Row(
        modifier = modifier
            .background(Color(0xCC000000), WireShape)
            .border(1.dp, borderColor, WireShape)
            .wireClickable(enabled = sensorAvailable, onClick = onRecenter)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!sensorAvailable) {
            WireText(
                text = "GYRO // NO SENSOR",
                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = hudColors.danger,
            )
        } else {
            // Live mini tilt crosshair (horizontal-only rail in X-only mode)
            Canvas(
                modifier = Modifier
                    .size(18.dp)
                    .border(0.75.dp, hudColors.line, WireShape)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxTravel = size.minDimension / 2f - 2.5.dp.toPx()
                drawLine(
                    color = if (lockY) hudColors.line else hudColors.lineSubtle,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = if (lockY) 1.dp.toPx() else 0.75.dp.toPx(),
                )
                if (!lockY) {
                    drawLine(
                        color = hudColors.lineSubtle,
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 0.75.dp.toPx(),
                    )
                }
                val dotY = if (lockY) cy else cy - axis.y.coerceIn(-1f, 1f) * maxTravel
                drawCircle(
                    color = hudColors.accent,
                    radius = 2.dp.toPx(),
                    center = Offset(
                        cx + axis.x.coerceIn(-1f, 1f) * maxTravel,
                        dotY,
                    ),
                )
            }
            WireText(
                text = "GYRO $targetLabel$modeSuffix",
                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = hudColors.textPrimary,
            )
            WireText(
                text = "⊕ ZERO",
                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = hudColors.accent,
            )
        }
    }
}

@Composable
private fun labelStyle() = WireTheme.type.titleLarge.copy(
    fontWeight = FontWeight.Bold
)

@Composable
private fun smallLabelStyle() = WireTheme.type.label.copy(
    fontWeight = FontWeight.Bold
)

@Composable
fun ModeGuideOverlay(
    guideText: String,
    modifier: Modifier = Modifier
) {
    val hudColors = WireTheme.colors
    var isVisible by remember { mutableStateOf(true) }

    if (isVisible) {
        Box(
            modifier = modifier
                .background(Color(0xCC000000), WireShape)
                .border(1.dp, hudColors.line, WireShape)
                .wireClickable { isVisible = false }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            WireText(
                text = guideText,
                color = hudColors.textPrimary.copy(alpha = 0.85f),
                style = WireTheme.type.monoSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            )
        }
    } else {
        Box(
            modifier = modifier
                .background(Color(0xAA000000), WireShape)
                .border(1.dp, hudColors.line, WireShape)
                .wireClickable { isVisible = true }
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            WireText(
                text = "GUIDE ▾",
                color = hudColors.textSecondary,
                style = WireTheme.type.labelSmall
            )
        }
    }
}
