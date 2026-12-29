package io.github.controlbridge.ui.remap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.GamepadKey
import io.github.controlbridge.models.GestureType
import io.github.controlbridge.models.Macro
import io.github.controlbridge.models.Mapping
import io.github.controlbridge.models.MappingAction
import io.github.controlbridge.models.Mode
import io.github.controlbridge.models.displayLabel
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.ui.components.WireBottomSheet
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireRadioIndicator
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireSegmentedControl
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.wireClickable

enum class ActionType { SINGLE_BUTTON, MULTI_BUTTON, MACRO }

@Composable
fun MappingEditorSheet(
    controlId: String,
    gesture: GestureType,
    currentMapping: Mapping?,
    availableMacros: List<Macro>,
    modes: List<Mode>,
    onSave: (Mapping?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = WireTheme.colors

    var actionType by remember {
        mutableStateOf(
            when (currentMapping?.action) {
                is MappingAction.ButtonPress -> ActionType.SINGLE_BUTTON
                is MappingAction.MultiButton -> ActionType.MULTI_BUTTON
                is MappingAction.TriggerMacro -> ActionType.MACRO
                else -> ActionType.SINGLE_BUTTON
            }
        )
    }

    var selectedKey by remember {
        mutableStateOf(
            (currentMapping?.action as? MappingAction.ButtonPress)?.key ?: GamepadKey.A
        )
    }

    var selectedKeys by remember {
        mutableStateOf(
            (currentMapping?.action as? MappingAction.MultiButton)?.keys?.toSet()
                ?: emptySet()
        )
    }

    var selectedMacroId by remember {
        mutableStateOf(
            (currentMapping?.action as? MappingAction.TriggerMacro)?.macroId ?: ""
        )
    }

    WireBottomSheet(
        onDismiss = onDismiss,
        title = gesture.displayName(),
        subtitle = "Control // $controlId",
    ) {
        WireSectionHeader(text = "Action Type", accent = true)
        WireSegmentedControl(
            options = listOf("Single", "Multi", "Macro"),
            selectedIndex = actionType.ordinal,
            onSelect = { idx -> actionType = ActionType.entries[idx] },
        )

        Spacer(Modifier.height(16.dp))

        when (actionType) {
            ActionType.SINGLE_BUTTON -> {
                WireSectionHeader(text = "Select Button")
                ButtonGrid(
                    selectedKeys = setOf(selectedKey),
                    onToggle = { key -> selectedKey = key },
                    singleSelect = true
                )
            }

            ActionType.MULTI_BUTTON -> {
                WireSectionHeader(text = "Select Buttons (Toggle)")
                ButtonGrid(
                    selectedKeys = selectedKeys,
                    onToggle = { key ->
                        selectedKeys = if (key in selectedKeys) selectedKeys - key
                        else selectedKeys + key
                    },
                    singleSelect = false
                )
                Spacer(Modifier.height(8.dp))
                WireText(
                    text = "Buttons stay held while your finger is on screen.",
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }

            ActionType.MACRO -> {
                if (availableMacros.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.danger.copy(alpha = 0.7f), WireShape)
                            .padding(12.dp),
                    ) {
                        WireText(
                            text = "[!] No macros defined. Create macros first via Manage Macros.",
                            style = WireTheme.type.monoSmall,
                            color = colors.danger,
                        )
                    }
                } else {
                    WireSectionHeader(text = "Select Macro")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableMacros.forEach { macro ->
                            val selected = selectedMacroId == macro.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) colors.accentDim else Color.Transparent, WireShape)
                                    .border(
                                        1.dp,
                                        if (selected) colors.accent else colors.line,
                                        WireShape,
                                    )
                                    .wireClickable { selectedMacroId = macro.id }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WireRadioIndicator(selected = selected)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    WireText(
                                        text = macro.name.uppercase(),
                                        style = WireTheme.type.titleSmall,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                    )
                                    WireText(
                                        text = "${macro.steps.size} STEP${if (macro.steps.size != 1) "S" else ""}",
                                        style = WireTheme.type.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WireTextButton(
                text = "Clear",
                color = colors.danger,
                onClick = { onSave(null) },
            )
            WireButton(
                text = "Save",
                onClick = {
                    val action = when (actionType) {
                        ActionType.SINGLE_BUTTON -> MappingAction.ButtonPress(selectedKey)
                        ActionType.MULTI_BUTTON -> {
                            if (selectedKeys.isEmpty()) return@WireButton
                            MappingAction.MultiButton(selectedKeys.toList())
                        }
                        ActionType.MACRO -> {
                            if (selectedMacroId.isEmpty()) return@WireButton
                            MappingAction.TriggerMacro(selectedMacroId)
                        }
                    }
                    onSave(Mapping(controlId = controlId, gesture = gesture, action = action))
                },
            )
        }
    }
}

@Composable
fun ButtonGrid(
    selectedKeys: Set<GamepadKey>,
    onToggle: (GamepadKey) -> Unit,
    singleSelect: Boolean
) {
    val colors = WireTheme.colors
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }
    val rows = listOf(
        listOf(GamepadKey.A, GamepadKey.B, GamepadKey.X, GamepadKey.Y),
        listOf(GamepadKey.DPAD_UP, GamepadKey.DPAD_DOWN, GamepadKey.DPAD_LEFT, GamepadKey.DPAD_RIGHT),
        listOf(GamepadKey.LB, GamepadKey.RB, GamepadKey.LT, GamepadKey.RT),
        listOf(GamepadKey.L3, GamepadKey.R3, GamepadKey.START, GamepadKey.SELECT)
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row.forEach { key ->
                    val isSelected = key in selectedKeys
                    val labelText = when (key) {
                        GamepadKey.START -> if (buttonStyle == ButtonStyle.PLAYSTATION) "OPT" else "START"
                        GamepadKey.SELECT -> if (buttonStyle == ButtonStyle.PLAYSTATION) "SHR" else "SELECT"
                        else -> key.displayLabel(buttonStyle)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .background(if (isSelected) colors.accent else Color.Transparent, WireShape)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.accent else colors.line,
                                shape = WireShape,
                            )
                            .wireClickable { onToggle(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        WireText(
                            text = labelText,
                            style = WireTheme.type.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) colors.onAccent else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
