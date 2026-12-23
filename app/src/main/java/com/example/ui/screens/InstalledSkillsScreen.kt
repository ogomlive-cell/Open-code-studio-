package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LocalSkill
import com.example.model.SkillFormat
import com.example.ui.components.ambientBreathingScale
import com.example.ui.components.animatedCyberBorder
import com.example.ui.components.shimmerSweep
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.staggeredReveal
import com.example.ui.theme.tactilePressScale

@Composable
fun InstalledSkillsScreen(
    skills: List<LocalSkill>,
    onToggleActive: (LocalSkill, Boolean) -> Unit,
    onCreateSkill: (
        title: String,
        author: String,
        category: String,
        description: String,
        rawContent: String,
        format: SkillFormat,
        activateImmediately: Boolean
    ) -> Unit,
    onUpdateSkill: (LocalSkill, String) -> Unit,
    onDeleteSkill: (LocalSkill) -> Unit,
    onImportFileUri: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var inspectingSkill by remember { mutableStateOf<LocalSkill?>(null) }
    var pendingDelete by remember { mutableStateOf<LocalSkill?>(null) }
    val haptics = LocalHapticFeedback.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFileUri(uri)
        }
    }

    val activeCount = remember(skills) { skills.count { it.isActive } }
    val totalKb = remember(skills) {
        val bytes = skills.sumOf { it.sizeBytes }
        String.format("%.1f KB", bytes / 1024f)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Header & Stats Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Installed Skills",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "opencode_skills/ • .md  .json  .yaml",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val addSrc = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CyberEmerald,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .ambientBreathingScale(active = true, peakScale = 1.03f, durationMs = 1_800)
                            .tactilePressScale(addSrc, targetScale = 0.93f)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerSweep(
                                enabled = true,
                                color = androidx.compose.ui.graphics.Color.White,
                                durationMs = 2_000,
                                maxAlpha = 0.28f
                            )
                            .testTag("add_custom_skill_button")
                            .clickable(
                                interactionSource = addSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showAddSheet = true
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_skill),
                                tint = OnCyberEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add Skill",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = OnCyberEmerald
                            )
                        }
                    }
                }

                // Compact Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SkillStatPill("INSTALLED", skills.size.toString(), CyberEmerald, Modifier.weight(1f))
                    SkillStatPill("ACTIVE", activeCount.toString(), StudioGold, Modifier.weight(1f))
                    SkillStatPill("DISK", totalKb, CyanStream, Modifier.weight(1f))
                }
            }

            if (skills.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_skills_module_1797985750518),
                            contentDescription = stringResource(R.string.cd_empty_skills),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(150.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Text(
                            text = stringResource(R.string.empty_skills_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.empty_skills_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddSheet = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberEmerald,
                                    contentColor = OnCyberEmerald
                                )
                            ) {
                                Text("Create Custom")
                            }
                            OutlinedButton(
                                onClick = {
                                    filePicker.launch(
                                        arrayOf("text/*", "application/json", "application/x-yaml", "*/*")
                                    )
                                },
                                border = BorderStroke(1.dp, ObsidianBorderBright)
                            ) {
                                Text("Import File")
                            }
                        }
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
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(skills, key = { _, s -> s.id }) { index, skill ->
                        LocalSkillCard(
                            skill = skill,
                            onToggle = { active ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleActive(skill, active)
                            },
                            onInspect = { inspectingSkill = skill },
                            onDelete = { pendingDelete = skill },
                            modifier = Modifier.staggeredReveal(index = index, key = skill.id)
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddCustomSkillSheet(
            onPickLocalFile = {
                showAddSheet = false
                filePicker.launch(arrayOf("text/*", "application/json", "application/x-yaml", "*/*"))
            },
            onSave = { title, author, category, description, rawContent, format, activate ->
                onCreateSkill(title, author, category, description, rawContent, format, activate)
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false }
        )
    }

    inspectingSkill?.let { skill ->
        InspectSkillSheet(
            skill = skill,
            onSave = { updated ->
                onUpdateSkill(skill, updated)
                inspectingSkill = null
            },
            onDismiss = { inspectingSkill = null }
        )
    }

    pendingDelete?.let { skill ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ObsidianCard,
            title = { Text("Remove Skill?") },
            text = { Text("Delete \"${skill.fileName}\" from local opencode_skills storage?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteSkill(skill)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = CoralError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SkillStatPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .shimmerSweep(enabled = true, color = accent, durationMs = 3_600, maxAlpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
    }
}

@Composable
private fun LocalSkillCard(
    skill: LocalSkill,
    onToggle: (Boolean) -> Unit,
    onInspect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (skill.isActive) CyberEmerald.copy(alpha = 0.65f) else ObsidianBorder,
        label = "skill_card_border"
    )
    val formatColor = when (skill.format) {
        SkillFormat.MARKDOWN -> CyberEmerald
        SkillFormat.YAML -> StudioGold
        SkillFormat.JSON -> CyanStream
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onInspect
            )
            .testTag("local_skill_card_${skill.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = formatColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = skill.format.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = formatColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = skill.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${skill.author} • ${skill.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = skill.isActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnCyberEmerald,
                        checkedTrackColor = CyberEmerald,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = ObsidianElevated,
                        uncheckedBorderColor = ObsidianBorderBright
                    ),
                    modifier = Modifier.testTag("skill_switch_${skill.id}")
                )
            }

            Text(
                text = skill.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${skill.fileName} • ${skill.sizeBytes} B",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (skill.isActive) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onInspect) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = stringResource(R.string.cd_view_skill),
                            tint = CyberEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_skill),
                            tint = CoralError.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomSkillSheet(
    onPickLocalFile: () -> Unit,
    onSave: (String, String, String, String, String, SkillFormat, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("Local Developer") }
    var category by remember { mutableStateOf("Custom") }
    var description by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(SkillFormat.MARKDOWN) }
    var activateNow by remember { mutableStateOf(true) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyberEmerald,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianCard,
        unfocusedContainerColor = ObsidianCard,
        focusedLabelColor = CyberEmerald,
        cursorColor = CyberEmerald
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Add Custom Skill",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Paste instructions, author from scratch, or import a file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }

            OutlinedButton(
                onClick = onPickLocalFile,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pick_local_file_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileOpen,
                    contentDescription = stringResource(R.string.cd_import_file),
                    tint = StudioGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pick Local .md / .json / .yaml File",
                    color = StudioGold,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Format selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkillFormat.entries.forEach { fmt ->
                    val selected = fmt == format
                    Surface(
                        onClick = { format = fmt },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyberEmeraldContainer else ObsidianCard,
                        border = BorderStroke(1.dp, if (selected) CyberEmerald else ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ".${fmt.extension.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Skill Title") },
                placeholder = { Text("e.g. Rust Memory Auditor") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_skill_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Short Summary") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Raw Skill Instructions / Rules") },
                placeholder = { Text("Paste Markdown, JSON, or YAML ruleset here…") },
                textStyle = CodeTextStyle,
                minLines = 5,
                maxLines = 9,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_skill_content_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Activate immediately for next session",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(
                    checked = activateNow,
                    onCheckedChange = { activateNow = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnCyberEmerald,
                        checkedTrackColor = CyberEmerald
                    )
                )
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(title, author, category, description, content, format, activateNow)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberEmerald,
                    contentColor = OnCyberEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_custom_skill_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save to opencode_skills/",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InspectSkillSheet(
    skill: LocalSkill,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editable by remember(skill.id) { mutableStateOf(skill.content) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = skill.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = skill.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberEmerald
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }

            OutlinedTextField(
                value = editable,
                onValueChange = { editable = it },
                textStyle = CodeTextStyle,
                minLines = 10,
                maxLines = 18,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberEmerald,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianVoid,
                    unfocusedContainerColor = ObsidianVoid,
                    cursorColor = CyberEmerald
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(editable) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberEmerald,
                    contentColor = OnCyberEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Text(
                    text = "Save Changes",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
