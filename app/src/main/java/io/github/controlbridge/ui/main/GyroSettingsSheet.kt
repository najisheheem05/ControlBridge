package io.github.controlbridge.ui.main

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.AnalogStickElement
import io.github.controlbridge.models.GyroAxisMode
import io.github.controlbridge.models.GyroTarget
import io.github.controlbridge.models.Profile
import io.github.controlbridge.ui.components.WireBottomSheet
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireSegmentedControl
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireSlider
import io.github.controlbridge.ui.components.WireSwitch
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.wireClickable
import kotlin.math.roundToInt

@Composable
fun GyroSettingsSheet(
    profile: Profile,
    onSave: (Profile) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = WireTheme.colors
    var gyro by remember(profile.id) { mutableStateOf(profile.gyro) }
    val initialLeftStickEnabled = remember(profile.id) {
        profile.layout.elements.filterIsInstance<AnalogStickElement>().firstOrNull()?.enabled ?: true
    }
    var leftStickEnabled by remember(profile.id) { mutableStateOf(initialLeftStickEnabled) }

    WireBottomSheet(
        onDismiss = onDismiss,
        title = "Gyro Setup",
        subtitle = profile.name,
    ) {
        // Master toggle
        GyroToggleRow(
            title = "Enable Gyro Control",
            description = "Drive analog input by tilting or rotating your phone",
            checked = gyro.enabled,
            onCheckedChange = { gyro = gyro.copy(enabled = it) },
        )

        Spacer(Modifier.height(8.dp))

        // Left joystick toggle right alongside gyro setup
        GyroToggleRow(
            title = "Left Joystick",
            description = if (leftStickEnabled) "Visible on controller layout" else "Disabled (replaced by gyro)",
            checked = leftStickEnabled,
            onCheckedChange = { leftStickEnabled = it },
        )

        Spacer(Modifier.height(14.dp))
        WireSectionHeader(text = "Target Axis", accent = true)
        WireSegmentedControl(
            options = listOf("Left Stick", "Right Stick"),
            selectedIndex = if (gyro.target == GyroTarget.LEFT_STICK) 0 else 1,
            onSelect = { idx ->
                gyro = gyro.copy(
                    target = if (idx == 0) GyroTarget.LEFT_STICK else GyroTarget.RIGHT_STICK
                )
            }
        )

        Spacer(Modifier.height(14.dp))
        WireSectionHeader(text = "Sensor Mode")
        WireSegmentedControl(
            options = listOf("Tilt Angle", "Gyro Rate"),
            selectedIndex = if (gyro.axisMode == GyroAxisMode.TILT_STEERING) 0 else 1,
            onSelect = { idx ->
                gyro = gyro.copy(
                    axisMode = if (idx == 0) GyroAxisMode.TILT_STEERING else GyroAxisMode.ANGULAR_VELOCITY
                )
            }
        )
        Spacer(Modifier.height(4.dp))
        WireText(
            text = if (gyro.axisMode == GyroAxisMode.TILT_STEERING) {
                "Steer smoothly by tilting left/right or forward/back relative to zero."
            } else {
                "Maps angular rotation speed directly to the stick (best for gyro aim)."
            },
            style = WireTheme.type.bodySmall,
            color = colors.textSecondary,
        )

        Spacer(Modifier.height(14.dp))
        WireSectionHeader(text = "Movement Mode")
        WireSegmentedControl(
            options = listOf("Normal (X+Y)", "X Only (No Y)"),
            selectedIndex = if (gyro.lockY) 1 else 0,
            onSelect = { idx ->
                gyro = gyro.copy(lockY = idx == 1)
            }
        )
        Spacer(Modifier.height(4.dp))
        WireText(
            text = if (gyro.lockY) {
                "Movement on X direction only — no movement on Y direction."
            } else {
                "Normal mode — full movement on both X and Y directions."
            },
            style = WireTheme.type.bodySmall,
            color = colors.textSecondary,
        )

        Spacer(Modifier.height(14.dp))
        WireSectionHeader(text = "Tuning")

        // Sensitivity
        GyroSliderRow(
            label = "Sensitivity",
            valueText = String.format("%.1f×", gyro.sensitivity),
            value = gyro.sensitivity,
            valueRange = 0.3f..3.0f,
            onValueChange = { gyro = gyro.copy(sensitivity = it) },
        )

        if (gyro.axisMode == GyroAxisMode.TILT_STEERING) {
            Spacer(Modifier.height(10.dp))
            GyroSliderRow(
                label = "Max Tilt Angle",
                valueText = "${gyro.maxTiltDegrees.roundToInt()}°",
                value = gyro.maxTiltDegrees,
                valueRange = 10f..60f,
                onValueChange = { gyro = gyro.copy(maxTiltDegrees = it) },
            )
        }

        Spacer(Modifier.height(10.dp))
        GyroSliderRow(
            label = "Deadzone",
            valueText = "${(gyro.deadzone * 100).roundToInt()}%",
            value = gyro.deadzone,
            valueRange = 0f..0.25f,
            onValueChange = { gyro = gyro.copy(deadzone = it) },
        )

        Spacer(Modifier.height(14.dp))
        WireSectionHeader(text = "Axes")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, WireShape),
        ) {
            InlineGyroSwitch("Invert X Axis", gyro.invertX) { gyro = gyro.copy(invertX = it) }
            if (!gyro.lockY) {
                WireDivider(color = colors.lineSubtle)
                InlineGyroSwitch("Invert Y Axis", gyro.invertY) { gyro = gyro.copy(invertY = it) }
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WireTextButton(
                text = "Cancel",
                color = colors.textSecondary,
                onClick = onDismiss,
            )
            WireButton(
                text = "Save",
                onClick = {
                    val updatedLayout = profile.layout.copy(
                        elements = profile.layout.elements.map { el ->
                            if (el is AnalogStickElement) el.copy(enabled = leftStickEnabled) else el
                        }
                    )
                    onSave(
                        profile.copy(
                            gyro = gyro,
                            layout = updatedLayout,
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                },
            )
        }
    }
}

@Composable
private fun GyroToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = title.uppercase(),
                style = WireTheme.type.titleSmall,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            WireText(
                text = description,
                style = WireTheme.type.bodySmall,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.width(12.dp))
        WireSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InlineGyroSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wireClickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WireText(
            text = label.uppercase(),
            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        WireSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun GyroSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = WireTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WireText(
                text = label.uppercase(),
                style = WireTheme.type.labelSmall,
                color = colors.textSecondary,
            )
            WireText(
                text = valueText,
                style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
            )
        }
        WireSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            accentColor = colors.accent,
        )
    }
}
