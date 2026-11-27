package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LedgerScreen
import com.example.ui.LedgerViewModel
import com.example.ui.RecordEditorSheet
import com.example.ui.SheetSettingsSheet
import com.example.ui.UiEvent
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SheetLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
        )
        setContent {
            SheetLedgerTheme {
                val viewModel: LedgerViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is UiEvent.ShowMessage -> {
                                Toast.makeText(this@MainActivity, event.message, Toast.LENGTH_SHORT).show()
                                snackbarHostState.showSnackbar(
                                    message = event.message,
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        }
                    }
                }

                if (uiState.isInitializing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LedgerScreen(
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        onRefresh = { viewModel.refreshRecords(silent = false) },
                        onOpenSettings = viewModel::openSettingsSheet,
                        onSearchChanged = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onToggleShowSettled = viewModel::toggleShowSettled,
                        onOpenAdd = viewModel::openAddEditor,
                        onOpenEdit = viewModel::openEditEditor,
                        onMarkSettled = viewModel::markSettled,
                    )

                    if (uiState.showSettingsSheet) {
                        SheetSettingsSheet(
                            config = uiState.config,
                            isSaving = uiState.isSavingSettings,
                            errorMessage = uiState.settingsError,
                            onDismiss = viewModel::dismissSettingsSheet,
                            onSave = viewModel::saveSheetSettings,
                            onClearExecUrl = viewModel::switchToReadOnlyMode,
                            onShowMessage = { msg ->
                                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                            },
                        )
                    }

                    uiState.editorState?.let { editor ->
                        RecordEditorSheet(
                            editor = editor,
                            isSaving = uiState.isSaving,
                            onDismiss = viewModel::dismissEditor,
                            onDateChanged = viewModel::onEditorDateChanged,
                            onAgeChanged = viewModel::onEditorAgeChanged,
                            onResetAge = viewModel::resetEditorAgeToAuto,
                            onCustomerCodeChanged = viewModel::onEditorCustomerCodeChanged,
                            onCustomerNameChanged = viewModel::onEditorCustomerNameChanged,
                            onTypeChanged = viewModel::onEditorTypeChanged,
                            onAccountChanged = viewModel::onEditorAccountChanged,
                            onAmountChanged = viewModel::onEditorAmountChanged,
                            onStatusChanged = viewModel::onEditorStatusChanged,
                            onSave = viewModel::saveEditorRecord,
                        )
                    }
                }
            }
        }
    }
}
