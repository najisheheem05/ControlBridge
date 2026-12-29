package io.github.controlbridge.ui.main

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.controlbridge.R
import io.github.controlbridge.WireTheme
import io.github.controlbridge.models.GameTemplate
import io.github.controlbridge.models.Profile
import io.github.controlbridge.profile.PresetCodec
import io.github.controlbridge.profile.PresetIO
import io.github.controlbridge.profile.PresetImportBus
import io.github.controlbridge.profile.PresetImportEvent
import io.github.controlbridge.profile.ProfileStorage
import io.github.controlbridge.ui.components.WireButton
import io.github.controlbridge.ui.components.WireChip
import io.github.controlbridge.ui.components.WireDialog
import io.github.controlbridge.ui.components.WireDivider
import io.github.controlbridge.ui.components.WireDropdownItem
import io.github.controlbridge.ui.components.WireDropdownMenu
import io.github.controlbridge.ui.components.WireIcon
import io.github.controlbridge.ui.components.WireIconButton
import io.github.controlbridge.ui.components.WireOutlinedButton
import io.github.controlbridge.ui.components.WireRadioIndicator
import io.github.controlbridge.ui.components.WireSectionHeader
import io.github.controlbridge.ui.components.WireShape
import io.github.controlbridge.ui.components.WireText
import io.github.controlbridge.ui.components.WireTextButton
import io.github.controlbridge.ui.components.WireTextField
import io.github.controlbridge.ui.components.cornerBrackets
import io.github.controlbridge.ui.components.wireClickable
import io.github.controlbridge.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfilesScreen(navigateTo: (String) -> Unit, viewModel: GPEmulationViewModel) {
    val context = LocalContext.current
    val colors = WireTheme.colors
    val profiles = remember {
        mutableStateListOf<Profile>().apply {
            val loaded = ProfileStorage.load(context)
            if (loaded.isEmpty()) {
                val initialProfiles = ProfileStorage.createInitialProfiles()
                addAll(initialProfiles)
                ProfileStorage.save(context, initialProfiles)
            } else {
                addAll(loaded)
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var gyroEditingProfile by remember { mutableStateOf<Profile?>(null) }
    var importCandidate by remember { mutableStateOf<Profile?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    val pendingImport by PresetImportBus.pending.collectAsState()
    val isActive by viewModel.isReceiverActive.collectAsState()
    var statusExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(isActive, statusExpanded) {
        if (statusExpanded) {
            delay(4000)
            statusExpanded = false
        }
    }

    fun openImportPreview(text: String, fromLink: Boolean) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (fromLink) PresetCodec.decodeLink(text) else PresetCodec.decode(text)
            }
            result.onSuccess { importCandidate = it }
                .onFailure { importError = it.message ?: "This preset could not be read." }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { PresetIO.readText(context, uri) }
                }
                result.onSuccess { openImportPreview(it, fromLink = false) }
                    .onFailure {
                        importError = it.message ?: "Could not read the preset file."
                    }
            }
        }
    }

    LaunchedEffect(pendingImport) {
        val event = pendingImport ?: return@LaunchedEffect
        PresetImportBus.consume()
        when (event) {
            is PresetImportEvent.Payload -> openImportPreview(event.text, event.fromLink)
            is PresetImportEvent.Error -> importError = event.message
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                ProfileStorage.save(context, profiles.toList())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Wireframe Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(colors.accent)
                            )
                            Spacer(Modifier.width(8.dp))
                            WireText(
                                text = "CONTROLBRIDGE",
                                style = WireTheme.type.titleLarge,
                                color = colors.textPrimary,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        WireText(
                            text = "XINPUT // WIFI CONTROLLER BRIDGE",
                            style = WireTheme.type.labelSmall,
                            color = colors.textSecondary,
                        )
                    }

                    ReceiverStatusChip(
                        isActive = isActive,
                        expanded = statusExpanded,
                        onExpandRequest = { statusExpanded = true }
                    )
                }
                WireDivider(color = colors.line)
            }

            if (profiles.isEmpty()) {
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
                            .padding(horizontal = 32.dp, vertical = 28.dp),
                    ) {
                        WireText(
                            text = "[ NO PROFILES ]",
                            style = WireTheme.type.titleMedium,
                            color = colors.textPrimary,
                        )
                        WireText(
                            text = "Create a controller layout or import a preset.",
                            style = WireTheme.type.bodySmall,
                            color = colors.textSecondary,
                        )
                        WireButton(
                            text = "Create Profile",
                            leadingIcon = R.drawable.ic_add,
                            onClick = { showCreateDialog = true },
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(164.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 88.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        WireSectionHeader(
                            text = "PROFILES [${profiles.size.toString().padStart(2, '0')}]",
                            accent = true,
                        )
                    }

                    itemsIndexed(profiles, key = { _, p -> p.id }) { index, profile ->
                        ProfileCard(
                            index = index + 1,
                            profile = profile,
                            onClick = { navigateTo("emulation/${it.id}/false") },
                            onEdit = { navigateTo("emulation/${it.id}/true") },
                            onRemap = { navigateTo("remap/${it.id}") },
                            onGyroSettings = { gyroEditingProfile = it },
                            onShare = { selected ->
                                runCatching { PresetIO.sharePreset(context, selected) }
                                    .onFailure { error ->
                                        Toast.makeText(
                                            context,
                                            error.message ?: "Could not share the preset.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            onShareLink = { selected ->
                                runCatching { PresetIO.shareLink(context, selected) }
                                    .onFailure { error ->
                                        Toast.makeText(
                                            context,
                                            error.message ?: "Could not share the preset link.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            onCopyLink = { selected ->
                                runCatching { PresetIO.copyLink(context, selected) }
                                    .onFailure { error ->
                                        Toast.makeText(
                                            context,
                                            error.message ?: "Could not copy the preset link.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            onDelete = {
                                profiles.remove(it)
                                ProfileStorage.save(context, profiles.toList())
                            }
                        )
                    }
                }
            }
        }

        // Sharp wireframe action button (no Material circle FAB)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .background(colors.background, WireShape)
                .border(1.dp, colors.accent, WireShape)
                .cornerBrackets(color = colors.textPrimary, length = 7.dp, strokeWidth = 1.5.dp)
                .wireClickable { showCreateDialog = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WireIcon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "Create Profile",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
                WireText(
                    text = "NEW PROFILE",
                    style = WireTheme.type.label.copy(fontWeight = FontWeight.Bold),
                    color = colors.accent,
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            existingNames = profiles.map { it.name }.toSet(),
            onDismiss = { showCreateDialog = false },
            onCreate = { template, name ->
                val newProfile = ProfileStorage.createFromTemplate(template, name)
                profiles.add(newProfile)
                ProfileStorage.save(context, profiles.toList())
                showCreateDialog = false
            },
            onImportFile = {
                showCreateDialog = false
                importFileLauncher.launch(
                    arrayOf(
                        "application/vnd.controlbridge.preset+json",
                        "application/json",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            },
            onImportLink = {
                showCreateDialog = false
                showLinkDialog = true
            }
        )
    }

    importCandidate?.let { candidate ->
        ImportPresetDialog(
            profile = candidate,
            existingNames = profiles.map { it.name }.toSet(),
            onDismiss = { importCandidate = null },
            onImport = { name ->
                profiles.add(candidate.copy(name = name))
                ProfileStorage.save(context, profiles.toList())
                importCandidate = null
                Toast.makeText(context, "Preset \"$name\" added", Toast.LENGTH_SHORT).show()
            }
        )
    }

    importError?.let { message ->
        WireDialog(
            onDismissRequest = { importError = null },
            title = "Import Failed",
            borderColor = colors.danger,
            content = {
                WireText(
                    text = message,
                    style = WireTheme.type.body,
                    color = colors.textSecondary,
                )
            },
            footer = {
                WireButton(
                    text = "OK",
                    accentColor = colors.danger,
                    onClick = { importError = null },
                )
            }
        )
    }

    if (showLinkDialog) {
        ImportLinkDialog(
            onDismiss = { showLinkDialog = false },
            onImport = { link ->
                showLinkDialog = false
                openImportPreview(link, fromLink = true)
            }
        )
    }

    gyroEditingProfile?.let { target ->
        GyroSettingsSheet(
            profile = target,
            onSave = { updated ->
                val idx = profiles.indexOfFirst { it.id == updated.id }
                if (idx != -1) {
                    profiles[idx] = updated
                    ProfileStorage.save(context, profiles.toList())
                }
                gyroEditingProfile = null
            },
            onDismiss = { gyroEditingProfile = null },
        )
    }
}

@Composable
private fun ImportLinkDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val colors = WireTheme.colors
    var link by remember { mutableStateOf("") }

    WireDialog(
        onDismissRequest = onDismiss,
        title = "Paste Preset Link",
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WireText(
                    text = "Paste a controlbridge://preset link that was shared with you.",
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
                WireTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = "Preset Link",
                    placeholder = "controlbridge://preset/...",
                    singleLine = false,
                    minLines = 2,
                )
            }
        },
        footer = {
            WireTextButton(
                text = "Cancel",
                color = colors.textSecondary,
                onClick = onDismiss,
            )
            WireButton(
                text = "Import",
                enabled = link.isNotBlank(),
                onClick = { onImport(link.trim()) },
            )
        }
    )
}

@Composable
private fun ImportPresetDialog(
    profile: Profile,
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val colors = WireTheme.colors
    var presetName by remember(profile) {
        mutableStateOf(ProfileStorage.generateUniqueName(profile.name, existingNames))
    }
    var isNameError by remember { mutableStateOf(false) }
    val mappingCount = profile.modes.sumOf { it.mappings.size }
    val macroCount = profile.modes.sumOf { it.macros.size }

    WireDialog(
        onDismissRequest = onDismiss,
        title = "Import Preset",
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.danger.copy(alpha = 0.7f), WireShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    WireText(
                        text = "[!] Only import presets from people you trust.",
                        style = WireTheme.type.monoSmall,
                        color = colors.danger,
                    )
                }

                WireText(
                    text = "${profile.modes.size} MODE${if (profile.modes.size != 1) "S" else ""}  ·  " +
                        "$mappingCount MAP${if (mappingCount != 1) "S" else ""}  ·  " +
                        "$macroCount MACRO${if (macroCount != 1) "S" else ""}",
                    style = WireTheme.type.label,
                    color = colors.accent,
                )

                WireTextField(
                    value = presetName,
                    onValueChange = {
                        presetName = it
                        isNameError = it.isBlank() || it.trim() in existingNames
                    },
                    label = "Preset Name",
                    singleLine = true,
                    isError = isNameError,
                    supportingText = if (isNameError) {
                        if (presetName.isBlank()) "Name cannot be empty" else "Name already exists"
                    } else null,
                )
            }
        },
        footer = {
            WireTextButton(
                text = "Cancel",
                color = colors.textSecondary,
                onClick = onDismiss,
            )
            WireButton(
                text = "Add Preset",
                enabled = presetName.trim().isNotBlank() && presetName.trim() !in existingNames,
                onClick = {
                    val trimmed = presetName.trim()
                    if (trimmed.isNotBlank() && trimmed !in existingNames) {
                        onImport(trimmed)
                    } else {
                        isNameError = true
                    }
                },
            )
        }
    )
}

@Composable
fun CreateProfileDialog(
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onCreate: (GameTemplate, String) -> Unit,
    onImportFile: () -> Unit,
    onImportLink: () -> Unit
) {
    val colors = WireTheme.colors
    var selectedTemplate by remember { mutableStateOf(GameTemplate.DEFAULT) }
    var profileName by remember {
        mutableStateOf(ProfileStorage.generateUniqueName(selectedTemplate.displayName, existingNames))
    }
    var isNameError by remember { mutableStateOf(false) }

    WireDialog(
        onDismissRequest = onDismiss,
        title = "New Profile",
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WireText(
                    text = "// SELECT TEMPLATE",
                    style = WireTheme.type.labelSmall,
                    color = colors.accent,
                )

                GameTemplate.entries.forEach { template ->
                    val isSelected = selectedTemplate == template
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) colors.accentDim else Color.Transparent, WireShape)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.accent else colors.line,
                                shape = WireShape,
                            )
                            .wireClickable {
                                selectedTemplate = template
                                profileName = ProfileStorage.generateUniqueName(template.displayName, existingNames)
                                isNameError = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WireRadioIndicator(selected = isSelected)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            WireText(
                                text = template.displayName.uppercase(),
                                style = WireTheme.type.titleSmall,
                                color = if (isSelected) colors.accent else colors.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            WireText(
                                text = template.description,
                                style = WireTheme.type.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                WireTextField(
                    value = profileName,
                    onValueChange = {
                        profileName = it
                        isNameError = it.isBlank() || it.trim() in existingNames
                    },
                    label = "Profile Name",
                    singleLine = true,
                    isError = isNameError,
                    supportingText = if (isNameError) {
                        if (profileName.isBlank()) "Name cannot be empty" else "Name already exists"
                    } else null,
                )

                WireDivider(color = colors.lineSubtle)

                WireText(
                    text = "// IMPORT PRESET",
                    style = WireTheme.type.labelSmall,
                    color = colors.textSecondary,
                )
                WireText(
                    text = "Load a .cbpreset file or a controlbridge:// link.",
                    style = WireTheme.type.bodySmall,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WireOutlinedButton(
                        text = "File",
                        leadingIcon = R.drawable.ic_file_download,
                        borderColor = colors.line,
                        onClick = onImportFile,
                        modifier = Modifier.weight(1f),
                    )
                    WireOutlinedButton(
                        text = "Link",
                        leadingIcon = R.drawable.ic_link,
                        borderColor = colors.line,
                        onClick = onImportLink,
                        modifier = Modifier.weight(1f),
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
                text = "Create",
                enabled = profileName.trim().isNotBlank() && profileName.trim() !in existingNames,
                onClick = {
                    val trimmed = profileName.trim()
                    if (trimmed.isNotBlank() && trimmed !in existingNames) {
                        onCreate(selectedTemplate, trimmed)
                    } else {
                        isNameError = true
                    }
                },
            )
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProfileCard(
    index: Int,
    profile: Profile,
    onClick: (Profile) -> Unit,
    onEdit: (Profile) -> Unit,
    onRemap: (Profile) -> Unit,
    onGyroSettings: (Profile) -> Unit,
    onShare: (Profile) -> Unit,
    onShareLink: (Profile) -> Unit,
    onCopyLink: (Profile) -> Unit,
    onDelete: (Profile) -> Unit
) {
    val colors = WireTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val mappingCount = profile.modes.sumOf { it.mappings.size }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.08f)
                .background(colors.background, WireShape)
                .border(1.dp, colors.line, WireShape)
                .cornerBrackets(color = colors.accent.copy(alpha = 0.75f), length = 8.dp, strokeWidth = 1.5.dp)
                .combinedClickable(
                    onClick = { onClick(profile) },
                    onLongClick = { menuExpanded = true }
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WireText(
                        text = index.toString().padStart(2, '0'),
                        style = WireTheme.type.label,
                        color = colors.accent,
                    )
                    if (profile.gyro.enabled) {
                        WireChip(
                            text = if (profile.gyro.lockY) "GYRO · X" else "GYRO",
                            color = colors.accent,
                            filled = true,
                        )
                    }
                }
                Box {
                    WireIconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp),
                    ) {
                        WireIcon(
                            painter = painterResource(R.drawable.ic_more_vert),
                            contentDescription = "Options",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    WireDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        WireDropdownItem(
                            text = "Edit Layout",
                            leadingIcon = R.drawable.ic_edit,
                            onClick = {
                                menuExpanded = false
                                onEdit(profile)
                            }
                        )
                        WireDropdownItem(
                            text = "Remap Controls",
                            leadingIcon = R.drawable.ic_tune,
                            onClick = {
                                menuExpanded = false
                                onRemap(profile)
                            }
                        )
                        WireDropdownItem(
                            text = "Gyro Settings",
                            leadingIcon = R.drawable.ic_refresh,
                            onClick = {
                                menuExpanded = false
                                onGyroSettings(profile)
                            }
                        )
                        WireDivider(color = colors.lineSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        WireDropdownItem(
                            text = "Share File",
                            leadingIcon = R.drawable.ic_share,
                            onClick = {
                                menuExpanded = false
                                onShare(profile)
                            }
                        )
                        WireDropdownItem(
                            text = "Share Link",
                            leadingIcon = R.drawable.ic_link,
                            onClick = {
                                menuExpanded = false
                                onShareLink(profile)
                            }
                        )
                        WireDropdownItem(
                            text = "Copy Link",
                            leadingIcon = R.drawable.ic_content_copy,
                            onClick = {
                                menuExpanded = false
                                onCopyLink(profile)
                            }
                        )
                        WireDivider(color = colors.lineSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        WireDropdownItem(
                            text = "Delete",
                            leadingIcon = R.drawable.ic_delete,
                            destructive = true,
                            onClick = {
                                menuExpanded = false
                                onDelete(profile)
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WireText(
                    text = profile.name.uppercase(),
                    style = WireTheme.type.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                WireText(
                    text = "${profile.modes.size} MODE${if (profile.modes.size != 1) "S" else ""} · $mappingCount MAP${if (mappingCount != 1) "S" else ""}",
                    style = WireTheme.type.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }

            Column {
                WireDivider(color = colors.lineSubtle)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WireText(
                        text = "XINPUT/WIFI",
                        style = WireTheme.type.labelSmall,
                        color = colors.textMuted,
                    )
                    WireText(
                        text = "RUN ▶",
                        style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiverStatusChip(
    isActive: Boolean,
    expanded: Boolean,
    onExpandRequest: () -> Unit
) {
    val colors = WireTheme.colors
    val statusColor = if (isActive) colors.success else colors.danger
    val text = if (isActive) "ONLINE" else "OFFLINE"

    Row(
        modifier = Modifier
            .background(statusColor.copy(alpha = 0.08f), WireShape)
            .border(1.dp, statusColor, WireShape)
            .wireClickable { onExpandRequest() }
            .padding(horizontal = if (expanded) 10.dp else 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(statusColor, WireShape)
        )
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(7.dp))
                WireText(
                    text = text,
                    color = statusColor,
                    style = WireTheme.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
