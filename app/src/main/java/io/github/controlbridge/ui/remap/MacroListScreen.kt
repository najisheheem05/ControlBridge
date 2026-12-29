package io.github.controlbridge.ui.remap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.ButtonStyle
import io.github.controlbridge.models.Macro
import io.github.controlbridge.models.MacroStep
import io.github.controlbridge.models.Profile
import io.github.controlbridge.models.displayLabel
import io.github.controlbridge.profile.ProfileStorage
import io.github.controlbridge.utils.settings.GlobalConfig
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireIconButton
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTopBar
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable

@Composable
fun MacroListScreen(
    profileId: String,
    modeId: String,
    navigateBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = WireTheme.colors
    var profile by remember {
        mutableStateOf(ProfileStorage.load(context, profileId)!!)
    }
    val mode = remember(profile, modeId) {
        profile.modes.find { it.id == modeId } ?: profile.modes.first()
    }

    var editingMacro by remember { mutableStateOf<Macro?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun saveProfile(updatedProfile: Profile) {
        profile = updatedProfile
        val profiles = ProfileStorage.load(context)
        val idx = profiles.indexOfFirst { it.id == profile.id }
        if (idx != -1) {
            profiles[idx] = updatedProfile
            ProfileStorage.save(context, profiles)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            WireTopBar(
                title = "Macros",
                subtitle = "Mode // ${mode.name}",
                onBack = navigateBack,
            )

            if (mode.macros.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .border(1.dp, colors.line, WireShape)
                            .cornerBrackets(color = colors.accent, length = 10.dp)
                            .padding(horizontal = 28.dp, vertical = 28.dp),
                    ) {
                        WireText(
                            text = "[ NO MACROS ]",
                            style = WireTheme.type.titleMedium,
                            color = colors.textPrimary,
                        )
                        WireText(
                            text = "Create button sequences with custom delays.",
                            style = WireTheme.type.bodySmall,
                            color = colors.textSecondary,
                        )
                        WireButton(
                            text = "New Macro",
                            leadingIcon = R.drawable.ic_add,
                            onClick = {
                                editingMacro = null
                                showEditor = true
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 88.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        WireSectionHeader(
                            text = "SEQUENCES [${mode.macros.size.toString().padStart(2, '0')}]",
                            accent = true,
                        )
                    }

                    itemsIndexed(mode.macros, key = { _, m -> m.id }) { index, macro ->
                        MacroCard(
                            index = index + 1,
                            macro = macro,
                            onEdit = {
                                editingMacro = macro
                                showEditor = true
                            },
                            onDelete = {
                                val updatedMode = mode.copy(
                                    macros = mode.macros.filter { it.id != macro.id }
                                )
                                val updatedProfile = profile.copy(
                                    modes = profile.modes.map {
                                        if (it.id == updatedMode.id) updatedMode else it
                                    }
                                )
                                saveProfile(updatedProfile)
                            }
                        )
                    }
                }
            }
        }

        if (mode.macros.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .background(colors.background, WireShape)
                    .border(1.dp, colors.accent, WireShape)
                    .cornerBrackets(color = colors.textPrimary, length = 7.dp, strokeWidth = 1.5.dp)
                    .wireClickable {
                        editingMacro = null
                        showEditor = true
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WireIcon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = "New Macro",
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    WireText(
                        text = "NEW MACRO",
                        style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                }
            }
        }
    }

    if (showEditor) {
        MacroEditorSheet(
            macro = editingMacro,
            onSave = { savedMacro ->
                val updatedMacros = if (editingMacro != null) {
                    mode.macros.map { if (it.id == savedMacro.id) savedMacro else it }
                } else {
                    mode.macros + savedMacro
                }
                val updatedMode = mode.copy(macros = updatedMacros)
                val updatedProfile = profile.copy(
                    modes = profile.modes.map {
                        if (it.id == updatedMode.id) updatedMode else it
                    }
                )
                saveProfile(updatedProfile)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
fun MacroCard(
    index: Int,
    macro: Macro,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = WireTheme.colors
    val buttonStyleId by GlobalConfig.buttonStyleFlow.collectAsState(initial = GlobalConfig.BUTTON_STYLE.string)
    val buttonStyle = remember(buttonStyleId) { ButtonStyle.fromId(buttonStyleId) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.line, WireShape)
            .wireClickable(onClick = onEdit)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WireText(
            text = index.toString().padStart(2, '0'),
            style = WireTheme.type.label,
            color = colors.accent,
            modifier = Modifier.padding(end = 12.dp),
        )

        Column(modifier = Modifier.weight(1f)) {
            WireText(
                text = macro.name.uppercase(),
                style = WireTheme.type.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            WireText(
                text = macro.steps.joinToString(" → ") { step ->
                    when (step) {
                        is MacroStep.Press -> "+${step.key.displayLabel(buttonStyle)}"
                        is MacroStep.Release -> "-${step.key.displayLabel(buttonStyle)}"
                        is MacroStep.Delay -> "${step.millis}ms"
                    }
                },
                style = WireTheme.type.monoSmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        WireIconButton(
            onClick = onEdit,
            borderColor = colors.lineSubtle,
            modifier = Modifier.size(34.dp),
        ) {
            WireIcon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = "Edit",
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        WireIconButton(
            onClick = onDelete,
            borderColor = colors.lineSubtle,
            modifier = Modifier.size(34.dp),
        ) {
            WireIcon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = "Delete",
                tint = colors.danger,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
