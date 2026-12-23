package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EngineMode
import com.example.model.StudioSettings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnCyberEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndpointSettingsSheet(
    settings: StudioSettings,
    termuxDetected: Boolean,
    skillsDirectoryPath: String,
    pingStatus: String?,
    isPinging: Boolean,
    onTestConnection: (String, String) -> Unit,
    onSave: (EngineMode, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember(settings) { mutableStateOf(settings.engineMode) }
    var baseUrl by remember(settings) { mutableStateOf(settings.apiBaseUrl) }
    var model by remember(settings) { mutableStateOf(settings.apiModel) }
    var apiKey by remember(settings) { mutableStateOf(settings.apiKey) }
    var systemPrefix by remember(settings) { mutableStateOf(settings.systemPrefix) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Runtime & Endpoint",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (termuxDetected) "Termux binaries detected on device"
                        else "Android /system/bin/sh sandbox active",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (termuxDetected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }

            // Mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EngineMode.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    Surface(
                        onClick = { selectedMode = mode },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) CyberEmeraldContainer else ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (selected) CyberEmerald else ObsidianBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (mode == EngineMode.SHELL) Icons.Outlined.Terminal
                                else Icons.Outlined.CloudSync,
                                contentDescription = mode.label,
                                tint = if (selected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (selected) CyberEmerald else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberEmerald,
                unfocusedBorderColor = ObsidianBorder,
                focusedContainerColor = ObsidianCard,
                unfocusedContainerColor = ObsidianCard,
                focusedLabelColor = CyberEmerald,
                cursorColor = CyberEmerald
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("OpenCode / OpenAI-Compatible Base URL") },
                placeholder = { Text("http://127.0.0.1:4096/v1") },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("endpoint_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model ID") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onTestConnection(baseUrl, apiKey) },
                    enabled = !isPinging,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag("ping_endpoint_button")
                ) {
                    if (isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyberEmerald
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = "Test endpoint",
                            modifier = Modifier.size(18.dp),
                            tint = CyberEmerald
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ping", color = CyberEmerald)
                }
            }

            if (pingStatus != null) {
                Text(
                    text = pingStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (pingStatus.startsWith("✓")) CyberEmerald else CoralError
                )
            }

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Bearer Token (Optional)") },
                placeholder = { Text("Leave blank for local unauthenticated server") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = systemPrefix,
                onValueChange = { systemPrefix = it },
                label = { Text("Base System Instruction") },
                minLines = 2,
                maxLines = 4,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "SKILLS STORAGE PATH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = skillsDirectoryPath,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberEmerald
                    )
                }
            }

            Button(
                onClick = {
                    onSave(selectedMode, baseUrl, model, apiKey, systemPrefix)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberEmerald,
                    contentColor = OnCyberEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_settings_button")
            ) {
                Text(
                    text = "Save Configuration",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
