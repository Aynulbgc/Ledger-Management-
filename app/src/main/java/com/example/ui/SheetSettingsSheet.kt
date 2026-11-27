package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConnectionConfig
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SheetLedgerThemeExtras
import com.example.util.AppsScriptTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetSettingsSheet(
    config: ConnectionConfig,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (spreadsheetId: String, sheetName: String, execUrl: String) -> Unit,
    onClearExecUrl: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val ledgerColors = SheetLedgerThemeExtras.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var spreadsheetId by remember(config.spreadsheetId) { mutableStateOf(config.spreadsheetId) }
    var sheetName by remember(config.sheetName) { mutableStateOf(config.sheetName) }
    var execUrl by remember(config.execUrl) { mutableStateOf(config.execUrl) }
    var showAppsScriptGuide by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Google Sheet Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Balances load directly from your Google Sheet when shared as 'Anyone with the link → Viewer'. Optionally add an Apps Script /exec URL to enable adding, editing, and settling rows.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = spreadsheetId,
                onValueChange = { spreadsheetId = it },
                label = { Text("Spreadsheet ID") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ledgerColors.emerald,
                    unfocusedBorderColor = ledgerColors.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_spreadsheet_id_input"),
            )

            OutlinedTextField(
                value = sheetName,
                onValueChange = { sheetName = it },
                label = { Text("Sheet / Tab Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ledgerColors.emerald,
                    unfocusedBorderColor = ledgerColors.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sheet_name_input"),
            )

            OutlinedTextField(
                value = execUrl,
                onValueChange = { execUrl = it },
                label = { Text("Optional: Apps Script (/exec) URL for Write Sync") },
                placeholder = {
                    Text(
                        "https://script.google.com/macros/s/.../exec",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = null,
                        tint = ledgerColors.emeraldBright,
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                            if (!clipText.isNullOrBlank()) {
                                execUrl = clipText
                            } else {
                                onShowMessage("Clipboard is empty")
                            }
                        },
                        modifier = Modifier.testTag("paste_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentPaste,
                            contentDescription = "Paste URL",
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ledgerColors.emerald,
                    unfocusedBorderColor = ledgerColors.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exec_url_input"),
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = ledgerColors.roseContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ledgerColors.roseBorder),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ledgerColors.roseBright,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = { onSave(spreadsheetId, sheetName, execUrl) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ledgerColors.emerald,
                    contentColor = Color(0xFF022C22),
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = Color(0xFF022C22),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Syncing Sheet…", fontWeight = FontWeight.Bold)
                } else {
                    Text("Save & Sync Sheet", fontWeight = FontWeight.Bold)
                }
            }

            if (config.execUrl.isNotBlank()) {
                TextButton(
                    onClick = onClearExecUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_read_only_button"),
                ) {
                    Text("Switch to Direct Read-Only Mode", color = ledgerColors.roseBright)
                }
            }

            OutlinedButton(
                onClick = { showAppsScriptGuide = !showAppsScriptGuide },
                border = BorderStroke(1.dp, ledgerColors.borderSubtle),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("toggle_apps_script_guide"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = ledgerColors.sky,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Apps Script Write-Sync Guide (Code.gs)",
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (showAppsScriptGuide) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = showAppsScriptGuide) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Open Google Sheet → Extensions → Apps Script.\n2. Paste Code.gs below.\n3. Deploy → New deployment → Web app (Execute as: Me, Who has access: Anyone) and paste the /exec URL above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Code.gs", AppsScriptTemplate.CODE_GS))
                            onShowMessage("Code.gs copied to clipboard")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ledgerColors.elevatedSurface,
                            contentColor = ledgerColors.emeraldBright,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copy_script_button"),
                    ) {
                        Icon(imageVector = Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy Code.gs")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, ledgerColors.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = AppsScriptTemplate.CODE_GS,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}
