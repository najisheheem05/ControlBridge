package io.github.controlbridge.ui.remap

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.AnalogStickElement
import io.github.controlbridge.models.ButtonElement
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.DpadElement
import io.github.controlbridge.models.GestureType
import io.github.controlbridge.models.Macro
import io.github.controlbridge.models.MappingAction
import io.github.controlbridge.models.Mode
import io.github.controlbridge.models.displayLabel
import io.github.controlbridge.profile.ProfileStorage
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireDropdownItem
import io.github.controlbridge.ui.components.WireDropdownMenu
import io.github.controlbridge.ui.components.WireOutlinedButton
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.wireClickable

@Composable
fun RemapScreen(
    profileId: String,
    navigateBack: () -> Unit,
    navigateToMacros: (String, String) -> Unit  // profileId, modeId
) {
    val context = LocalContext.current
    val colors = WireTheme.colors
    var profile by remember {
        mutableStateOf(ProfileStorage.load(context, profileId)!!)
    }
    var selectedModeId by remember { mutableStateOf(profile.activeModeId) }
    val activeMode = remember(selectedModeId, profile) {
        profile.modes.find { it.id == selectedModeId } ?: profile.modes.first()
    }
    val buttons = remember(profile) {
        profile.layout.elements.flatMap { el ->
            when (el) {
                is ButtonElement -> listOf(el)
                is DpadElement -> el.subButtons()
                is AnalogStickElement -> emptyList()
            }
        }
    }

    var editingControl by remember { mutableStateOf<String?>(null) }
    var editingGesture by remember { mutableStateOf<GestureType?>(null) }
    var showMappingEditor by remember { mutableStateOf(false) }
    var modeDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        WireTopBar(
            title = "Remap",
            subtitle = profile.name,
            onBack = navigateBack,
            actions = {
                Box {
                    Row(
                        modifier = Modifier
                            .border(1.dp, colors.accent, WireShape)
                            .wireClickable { modeDropdownExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WireText(
                            text = "▾ ${activeMode.name.uppercase()}",
                            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                            maxLines = 1,
                        )
                    }
                    WireDropdownMenu(
                        expanded = modeDropdownExpanded,
                        onDismissRequest = { modeDropdownExpanded = false },
                    ) {
                        profile.modes.forEach { mode ->
                            WireDropdownItem(
                                text = mode.name,
                                selected = mode.id == selectedModeId,
                                onClick = {
                                    selectedModeId = mode.id
                                    modeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WireOutlinedButton(
                text = "Manage Macros (${activeMode.macros.size})",
                leadingIcon = R.drawable.ic_add,
                borderColor = colors.accent,
                textColor = colors.accent,
                onClick = { navigateToMacros(profileId, selectedModeId) },
                modifier = Modifier.fillMaxWidth(),
            )

            buttons.forEach { button ->
                ControlGestureSection(
                    button = button,
                    activeMode = activeMode,
                    onEditGesture = { gesture ->
                        editingControl = button.id
                        editingGesture = gesture
                        showMappingEditor = true
                    }
                )
            }

            // Analog stick info block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, WireShape)
                    .padding(14.dp),
            ) {
                WireSectionHeader(text = "Analog Stick")
                Spacer(Modifier.height(4.dp))
                WireText(
                    text = "Maps directly to left analog axis (no gesture remapping).",
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showMappingEditor && editingControl != null && editingGesture != null) {
        MappingEditorSheet(
            controlId = editingControl!!,
            gesture = editingGesture!!,
            currentMapping = activeMode.mappings.find {
                it.controlId == editingControl && it.gesture == editingGesture
            },
            availableMacros = activeMode.macros,
            modes = profile.modes,
            onSave = { newMapping ->
                val updatedMappings = activeMode.mappings
                    .filter { !(it.controlId == editingControl && it.gesture == editingGesture) }
                    .toMutableList()
                if (newMapping != null) {
                    updatedMappings.add(newMapping)
                }
                val updatedMode = activeMode.copy(mappings = updatedMappings)
                profile = profile.copy(
                    modes = profile.modes.map { if (it.id == updatedMode.id) updatedMode else it },
                    updatedAt = System.currentTimeMillis()
                )
                val profiles = ProfileStorage.load(context)
                val idx = profiles.indexOfFirst { it.id == profile.id }
                if (idx != -1) {
                    profiles[idx] = profile
                    ProfileStorage.save(context, profiles)
                }
                showMappingEditor = false
            },
            onDismiss = { showMappingEditor = false }
        )
    }
}

@Composable
fun ControlGestureSection(
    button: ButtonElement,
    activeMode: Mode,
    onEditGesture: (GestureType) -> Unit
) {
    val colors = WireTheme.colors
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }
    val keyLabel = button.key.displayLabel(buttonStyle)
    val displayTitle = button.label?.takeIf { it.isNotBlank() }?.let { "$keyLabel · $it" } ?: keyLabel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.accentDim.copy(alpha = 0.4f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WireText(
                text = "BTN // ${displayTitle.uppercase()}",
                style = WireTheme.type.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            val mappedCount = activeMode.mappings.count { it.controlId == button.id }
            WireText(
                text = "$mappedCount/${GestureType.entries.size}",
                style = WireTheme.type.labelSmall,
                color = if (mappedCount > 0) colors.accent else colors.textMuted,
            )
        }
        WireDivider(color = colors.line)

        GestureType.entries.forEachIndexed { idx, gesture ->
            val mapping = activeMode.mappings.find {
                it.controlId == button.id && it.gesture == gesture
            }
            GestureRow(
                gestureName = gesture.displayName(),
                actionText = mapping?.action?.displayText(activeMode.macros, buttonStyle) ?: "(unmapped)",
                isMapped = mapping != null,
                onEdit = { onEditGesture(gesture) }
            )
            if (idx < GestureType.entries.lastIndex) {
                WireDivider(color = colors.lineSubtle)
            }
        }
    }
}

@Composable
fun GestureRow(
    gestureName: String,
    actionText: String,
    isMapped: Boolean,
    onEdit: () -> Unit
) {
    val colors = WireTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wireClickable(onClick = onEdit)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WireText(
            text = gestureName,
            modifier = Modifier.width(96.dp),
            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
        )
        WireText(
            text = "→",
            modifier = Modifier.padding(horizontal = 8.dp),
            style = WireTheme.type.monoSmall,
            color = if (isMapped) colors.accent else colors.textMuted,
        )
        WireText(
            text = actionText,
            modifier = Modifier.weight(1f),
            style = WireTheme.type.mono,
            color = if (isMapped) colors.accent else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        WireText(
            text = "EDIT",
            style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textSecondary,
        )
    }
}

fun GestureType.displayName(): String = when (this) {
    GestureType.TAP -> "TAP"
    GestureType.SWIPE_UP -> "SWIPE UP"
    GestureType.SWIPE_DOWN -> "SWIPE DOWN"
    GestureType.SWIPE_LEFT -> "SWIPE LEFT"
    GestureType.SWIPE_RIGHT -> "SWIPE RIGHT"
}

fun MappingAction.displayText(
    macros: List<Macro> = emptyList(),
    buttonStyle: ButtonStyle = ButtonStyle.XBOX,
): String = when (this) {
    is MappingAction.ButtonPress -> key.displayLabel(buttonStyle)
    is MappingAction.MultiButton -> keys.joinToString(" + ") { it.displayLabel(buttonStyle) }
    is MappingAction.TriggerMacro -> {
        val macroName = macros.firstOrNull { it.id == macroId }?.name
        if (macroName != null) "Macro: $macroName" else "Macro: $macroId"
    }
    is MappingAction.SwitchMode -> "Switch Mode"
}
