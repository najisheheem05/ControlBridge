package io.github.controlbridge.ui.remap

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.Macro
import io.github.controlbridge.models.MacroStep
import io.github.controlbridge.models.displayLabel
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.ui.components.WireBottomSheet
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireDialog
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireIconButton
import io.github.controlbridge.ui.components.WireOutlinedButton
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireSegmentedControl
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.WireTextField
import java.util.UUID

@Composable
fun MacroEditorSheet(
    macro: Macro?,
    onSave: (Macro) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = WireTheme.colors
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }
    var name by remember { mutableStateOf(macro?.name ?: "") }
    var steps by remember { mutableStateOf(macro?.steps?.toMutableList() ?: mutableListOf()) }
    var showAddStep by remember { mutableStateOf(false) }

    WireBottomSheet(
        onDismiss = onDismiss,
        title = if (macro != null) "Edit Macro" else "New Macro",
        subtitle = "${steps.size} STEP${if (steps.size != 1) "S" else ""}",
    ) {
        WireTextField(
            value = name,
            onValueChange = { name = it },
            label = "Macro Name",
            placeholder = "e.g. Quick Combo",
            singleLine = true,
        )

        Spacer(Modifier.height(16.dp))
        WireSectionHeader(text = "Steps", accent = true)

        if (steps.isEmpty()) {
            WireText(
                text = "No steps yet. Add steps below.",
                style = WireTheme.type.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, WireShape)
            ) {
                steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WireText(
                            text = (index + 1).toString().padStart(2, '0'),
                            modifier = Modifier.width(30.dp),
                            style = WireTheme.type.labelSmall,
                            color = colors.accent,
                        )
                        WireText(
                            text = when (step) {
                                is MacroStep.Press -> "PRESS  ${step.key.displayLabel(buttonStyle)}"
                                is MacroStep.Release -> "RELEASE  ${step.key.displayLabel(buttonStyle)}"
                                is MacroStep.Delay -> "DELAY  ${step.millis}ms"
                            },
                            modifier = Modifier.weight(1f),
                            style = WireTheme.type.monoSmall,
                            color = colors.textPrimary,
                        )
                        WireIconButton(
                            onClick = {
                                steps = steps.toMutableList().also { it.removeAt(index) }
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            WireText(
                                text = "✕",
                                style = WireTheme.type.monoSmall,
                                color = colors.danger,
                            )
                        }
                    }
                    if (index < steps.lastIndex) {
                        WireDivider(color = colors.lineSubtle)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        WireOutlinedButton(
            text = "Add Step",
            leadingIcon = R.drawable.ic_add,
            borderColor = colors.lineStrong,
            onClick = { showAddStep = true },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(20.dp))

        WireButton(
            text = "Save Macro",
            onClick = {
                if (name.isNotBlank() && steps.isNotEmpty()) {
                    onSave(
                        Macro(
                            id = macro?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            steps = steps.toList()
                        )
                    )
                }
            },
            enabled = name.isNotBlank() && steps.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showAddStep) {
        AddStepDialog(
            onAdd = { step ->
                steps = steps.toMutableList().also { it.add(step) }
                showAddStep = false
            },
            onDismiss = { showAddStep = false }
        )
    }
}

@Composable
fun AddStepDialog(
    onAdd: (MacroStep) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = WireTheme.colors
    var stepType by remember { mutableIntStateOf(0) } // 0=Press, 1=Release, 2=Delay
    var selectedKey by remember { mutableStateOf(GamepadKey.A) }
    var delayMs by remember { mutableStateOf("50") }

    WireDialog(
        onDismissRequest = onDismiss,
        title = "Add Step",
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                WireSegmentedControl(
                    options = listOf("Press", "Release", "Delay"),
                    selectedIndex = stepType,
                    onSelect = { stepType = it },
                )

                if (stepType < 2) {
                    WireText(
                        text = "// BUTTON",
                        style = WireTheme.type.labelSmall,
                        color = colors.textSecondary,
                    )
                    ButtonGrid(
                        selectedKeys = setOf(selectedKey),
                        onToggle = { selectedKey = it },
                        singleSelect = true
                    )
                } else {
                    WireTextField(
                        value = delayMs,
                        onValueChange = { delayMs = it.filter { c -> c.isDigit() } },
                        label = "Delay (ms)",
                        placeholder = "50",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            }
        },
        footer = {
            WireTextButton(
                text = "Cancel",
                color = colors.textSecondary,
                onClick = onDismiss,
            )
            WireButton(
                text = "Add",
                onClick = {
                    val step = when (stepType) {
                        0 -> MacroStep.Press(selectedKey)
                        1 -> MacroStep.Release(selectedKey)
                        else -> MacroStep.Delay(delayMs.toLongOrNull() ?: 50)
                    }
                    onAdd(step)
                },
            )
        }
    )
}
