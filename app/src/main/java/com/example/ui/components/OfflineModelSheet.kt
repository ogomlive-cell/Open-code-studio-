package com.example.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Memory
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.StudioSettings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.StudioGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineModelSheet(
    settings: StudioSettings,
    pingStatus: String?,
    isPinging: Boolean,
    onTestConnection: (String, String) -> Unit,
    onSpeak: (String) -> Unit,
    onSave: (baseUrl: String, modelName: String, modelFileName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var baseUrl by remember(settings) { mutableStateOf(settings.offlineBaseUrl) }
    var modelName by remember(settings) { mutableStateOf(settings.offlineModelName) }
    var pickedFile by remember(settings) { mutableStateOf(settings.offlineModelFileName) }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var name = "local_model.gguf"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                }
            pickedFile = name
            modelName = name.substringBeforeLast('.')
            onSpeak("Selected offline model file $name.")
        }
    }

    val presets = listOf(
        "Ollama" to "http://127.0.0.1:11434/v1",
        "llama.cpp" to "http://127.0.0.1:8080/v1",
        "LM Studio" to "http://127.0.0.1:1234/v1",
        "OpenCode Local" to "http://127.0.0.1:4096/v1"
    )

    val modelSuggestions = listOf(
        "qwen2.5-coder:3b",
        "deepseek-r1:1.5b",
        "llama3.2:3b",
        "phi4-mini",
        "gemma3:4b"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioGold,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianCard,
        unfocusedContainerColor = ObsidianCard,
        focusedLabelColor = StudioGold,
        cursorColor = StudioGold
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = StudioGold
                    )
                    Column {
                        Text("Offline Local AI Model", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Plug in any GGUF file or localhost AI runner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close offline model sheet")
                }
            }

            OutlinedButton(
                onClick = {
                    onSpeak("Opening file picker to select your offline AI model.")
                    modelPicker.launch(arrayOf("*/*"))
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("pick_offline_model_button")
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = StudioGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pickedFile.isBlank()) "Pick Local Model (.gguf / .bin / .onnx)" else "Model: $pickedFile",
                    color = StudioGold,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Text(
                text = "LOCAL RUNNER PRESETS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { (label, url) ->
                    val active = baseUrl.trim().equals(url, ignoreCase = true)
                    Surface(
                        onClick = {
                            baseUrl = url
                            onSpeak("Selected $label localhost endpoint.")
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) CyberEmeraldContainer else ObsidianCard,
                        border = BorderStroke(1.dp, if (active) CyberEmerald else ObsidianBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) CyberEmerald else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Offline Localhost Endpoint URL") },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Any Model Name / ID") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        onSpeak("Testing offline localhost model endpoint.")
                        onTestConnection(baseUrl, "")
                    },
                    enabled = !isPinging,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.heightIn(min = 56.dp)
                ) {
                    if (isPinging) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StudioGold)
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = "Ping local AI", tint = StudioGold, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test", color = StudioGold)
                }
            }

            if (pingStatus != null) {
                Text(
                    text = pingStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (pingStatus.startsWith("✓")) CyberEmerald else CoralError
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modelSuggestions) { suggestion ->
                    Surface(
                        onClick = {
                            modelName = suggestion
                            onSpeak("Model set to $suggestion.")
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(suggestion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(baseUrl, modelName, pickedFile)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = OnCyberEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_offline_model_button")
            ) {
                Text(
                    text = "Save & Use Offline Model",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
