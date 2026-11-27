package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppsScriptLedgerService
import com.example.data.ConnectionConfig
import com.example.data.PreferencesRepository
import com.example.model.CategoryFilter
import com.example.model.LedgerAccount
import com.example.model.LedgerRecord
import com.example.model.LedgerStatus
import com.example.model.LedgerSummary
import com.example.model.LedgerType
import com.example.util.AppsScriptTemplate
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordEditorState(
    val editingRowIndex: Int? = null,
    val date: String = Formatters.todayIsoDate(),
    val ageInput: String = "0",
    val isAgeManuallyOverridden: Boolean = false,
    val customerCode: String = "",
    val customerName: String = "",
    val type: LedgerType = LedgerType.RECEIVABLE,
    val account: LedgerAccount = LedgerAccount.ACCOUNT_RECEIVABLES,
    val amountInput: String = "",
    val status: LedgerStatus = LedgerStatus.ACTIVE,
    val validationError: String? = null,
) {
    val isEditMode: Boolean get() = editingRowIndex != null
}

data class LedgerUiState(
    val isInitializing: Boolean = true,
    val config: ConnectionConfig = ConnectionConfig(),
    val isWriteEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSavingSettings: Boolean = false,
    val settlingRowIndex: Int? = null,
    val records: List<LedgerRecord> = emptyList(),
    val summary: LedgerSummary = LedgerSummary(),
    val searchQuery: String = "",
    val selectedCategory: CategoryFilter = CategoryFilter.ALL,
    val showSettled: Boolean = false,
    val filteredRecords: List<LedgerRecord> = emptyList(),
    val errorMessage: String? = null,
    val settingsError: String? = null,
    val showSettingsSheet: Boolean = false,
    val editorState: RecordEditorState? = null,
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
}

private data class InternalLedgerState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSavingSettings: Boolean = false,
    val settlingRowIndex: Int? = null,
    val records: List<LedgerRecord> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: CategoryFilter = CategoryFilter.ALL,
    val showSettled: Boolean = false,
    val errorMessage: String? = null,
    val settingsError: String? = null,
    val showSettingsSheet: Boolean = false,
    val editorState: RecordEditorState? = null,
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = PreferencesRepository(application)
    private val service = AppsScriptLedgerService()

    private val internalState = MutableStateFlow(InternalLedgerState())
    private val configState = MutableStateFlow<ConnectionConfig?>(null)

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<LedgerUiState> = combine(configState, internalState) { cfg, state ->
        if (cfg == null) {
            LedgerUiState(isInitializing = true)
        } else {
            val summary = LedgerSummary.fromRecords(state.records)
            val filtered = filterRecords(
                records = state.records,
                query = state.searchQuery,
                category = state.selectedCategory,
                showSettled = state.showSettled,
            )
            LedgerUiState(
                isInitializing = false,
                config = cfg,
                isWriteEnabled = cfg.execUrl.isNotBlank(),
                isLoading = state.isLoading,
                isSaving = state.isSaving,
                isSavingSettings = state.isSavingSettings,
                settlingRowIndex = state.settlingRowIndex,
                records = state.records,
                summary = summary,
                searchQuery = state.searchQuery,
                selectedCategory = state.selectedCategory,
                showSettled = state.showSettled,
                filteredRecords = filtered,
                errorMessage = state.errorMessage,
                settingsError = state.settingsError,
                showSettingsSheet = state.showSettingsSheet,
                editorState = state.editorState,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(isInitializing = true),
    )

    private var lastLoadedConfig: ConnectionConfig? = null

    init {
        viewModelScope.launch {
            preferences.connectionConfig.collect { cfg ->
                configState.value = cfg
                if (cfg != lastLoadedConfig) {
                    lastLoadedConfig = cfg
                    refreshRecords(silent = true)
                }
            }
        }
    }

    fun openSettingsSheet() {
        internalState.update { it.copy(showSettingsSheet = true, settingsError = null) }
    }

    fun dismissSettingsSheet() {
        internalState.update { it.copy(showSettingsSheet = false, settingsError = null) }
    }

    fun saveSheetSettings(spreadsheetId: String, sheetName: String, rawExecUrl: String) {
        val cleanId = spreadsheetId.trim().ifEmpty { AppsScriptTemplate.DEFAULT_SPREADSHEET_ID }
        val cleanTab = sheetName.trim().ifEmpty { AppsScriptTemplate.DEFAULT_SHEET_NAME }
        val cleanUrl = rawExecUrl.trim()

        if (cleanUrl.isNotEmpty() &&
            (!cleanUrl.startsWith("https://", ignoreCase = true) ||
                !cleanUrl.contains("/exec", ignoreCase = true))
        ) {
            internalState.update {
                it.copy(
                    settingsError = "Apps Script Web App URL must start with https:// and end with /exec (or leave blank for read-only mode)."
                )
            }
            return
        }

        viewModelScope.launch {
            internalState.update { it.copy(isSavingSettings = true, settingsError = null) }
            val result = if (cleanUrl.isNotEmpty()) {
                service.fetchRecords(cleanUrl, cleanId, cleanTab)
            } else {
                service.fetchPublicSheetRecords(cleanId, cleanTab)
            }

            result.fold(
                onSuccess = { rows ->
                    val newConfig = ConnectionConfig(
                        execUrl = cleanUrl,
                        spreadsheetId = cleanId,
                        sheetName = cleanTab,
                    )
                    lastLoadedConfig = newConfig
                    preferences.saveConnection(cleanUrl, cleanId, cleanTab)
                    internalState.update {
                        it.copy(
                            isSavingSettings = false,
                            showSettingsSheet = false,
                            settingsError = null,
                            records = rows,
                            errorMessage = null,
                        )
                    }
                    val modeLabel = if (cleanUrl.isNotEmpty()) "Read & Write synced" else "Live Read synced"
                    _events.emit(UiEvent.ShowMessage("$modeLabel (${rows.size} rows)"))
                },
                onFailure = { err ->
                    internalState.update {
                        it.copy(
                            isSavingSettings = false,
                            settingsError = err.message ?: "Failed to connect to Google Sheet.",
                        )
                    }
                },
            )
        }
    }

    fun switchToReadOnlyMode() {
        val cfg = configState.value ?: return
        viewModelScope.launch {
            preferences.clearConnection()
            val updated = cfg.copy(execUrl = "")
            lastLoadedConfig = updated
            internalState.update { it.copy(showSettingsSheet = false, settingsError = null) }
            refreshRecords(silent = false)
        }
    }

    fun refreshRecords(silent: Boolean = false) {
        val cfg = configState.value ?: return

        viewModelScope.launch {
            internalState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = if (cfg.execUrl.isNotBlank()) {
                service.fetchRecords(cfg.execUrl, cfg.spreadsheetId, cfg.sheetName)
            } else {
                service.fetchPublicSheetRecords(cfg.spreadsheetId, cfg.sheetName)
            }

            result.fold(
                onSuccess = { rows ->
                    internalState.update {
                        it.copy(isLoading = false, records = rows, errorMessage = null)
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage("Ledger synced (${rows.size} rows)"))
                    }
                },
                onFailure = { err ->
                    val message = err.message ?: "Failed to load Google Sheet."
                    internalState.update {
                        it.copy(isLoading = false, errorMessage = message)
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage(message, isError = true))
                    }
                },
            )
        }
    }

    fun updateSearchQuery(query: String) {
        internalState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: CategoryFilter) {
        internalState.update { it.copy(selectedCategory = category) }
    }

    fun toggleShowSettled() {
        internalState.update { it.copy(showSettled = !it.showSettled) }
    }

    fun openAddEditor() {
        val today = Formatters.todayIsoDate()
        internalState.update {
            it.copy(
                editorState = RecordEditorState(
                    editingRowIndex = null,
                    date = today,
                    ageInput = Formatters.calculateAgeDays(today).toString(),
                    isAgeManuallyOverridden = false,
                    type = LedgerType.RECEIVABLE,
                    account = LedgerAccount.ACCOUNT_RECEIVABLES,
                    status = LedgerStatus.ACTIVE,
                )
            )
        }
    }

    fun openEditEditor(record: LedgerRecord) {
        internalState.update {
            it.copy(
                editorState = RecordEditorState(
                    editingRowIndex = record.rowIndex,
                    date = record.date,
                    ageInput = record.age.toString(),
                    isAgeManuallyOverridden = record.age != Formatters.calculateAgeDays(record.date),
                    customerCode = record.customerCode,
                    customerName = record.customerName,
                    type = record.type,
                    account = record.account,
                    amountInput = if (record.payableAmount % 1.0 == 0.0) {
                        record.payableAmount.toLong().toString()
                    } else {
                        record.payableAmount.toString()
                    },
                    status = record.status,
                )
            )
        }
    }

    fun dismissEditor() {
        internalState.update { it.copy(editorState = null) }
    }

    fun onEditorDateChanged(isoDate: String) {
        val computedAge = Formatters.calculateAgeDays(isoDate)
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(
                editorState = editor.copy(
                    date = isoDate,
                    ageInput = computedAge.toString(),
                    isAgeManuallyOverridden = false,
                    validationError = null,
                )
            )
        }
    }

    fun onEditorAgeChanged(ageText: String) {
        val digitsOnly = ageText.filter { it.isDigit() }
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            val autoAge = Formatters.calculateAgeDays(editor.date).toString()
            state.copy(
                editorState = editor.copy(
                    ageInput = digitsOnly,
                    isAgeManuallyOverridden = digitsOnly != autoAge,
                    validationError = null,
                )
            )
        }
    }

    fun resetEditorAgeToAuto() {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(
                editorState = editor.copy(
                    ageInput = Formatters.calculateAgeDays(editor.date).toString(),
                    isAgeManuallyOverridden = false,
                )
            )
        }
    }

    fun onEditorCustomerCodeChanged(value: String) {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(customerCode = value, validationError = null))
        }
    }

    fun onEditorCustomerNameChanged(value: String) {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(customerName = value, validationError = null))
        }
    }

    fun onEditorTypeChanged(type: LedgerType) {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            val updatedAccount = when (type) {
                LedgerType.PAYABLE -> LedgerAccount.ACCOUNT_PAYABLES
                LedgerType.RECEIVABLE -> {
                    if (editor.account.type == LedgerType.RECEIVABLE) {
                        editor.account
                    } else {
                        LedgerAccount.ACCOUNT_RECEIVABLES
                    }
                }
            }
            state.copy(
                editorState = editor.copy(
                    type = type,
                    account = updatedAccount,
                    validationError = null,
                )
            )
        }
    }

    fun onEditorAccountChanged(account: LedgerAccount) {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(account = account, validationError = null))
        }
    }

    fun onEditorAmountChanged(value: String) {
        val sanitized = buildString {
            var hasDot = false
            for (ch in value) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !hasDot) {
                    hasDot = true
                    append(ch)
                }
            }
        }
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(amountInput = sanitized, validationError = null))
        }
    }

    fun onEditorStatusChanged(status: LedgerStatus) {
        internalState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(status = status))
        }
    }

    fun saveEditorRecord() {
        val cfg = configState.value ?: return
        if (cfg.execUrl.isBlank()) return
        val editor = internalState.value.editorState ?: return

        val customerCode = editor.customerCode.trim()
        val customerName = editor.customerName.trim()
        val amount = editor.amountInput.trim().toDoubleOrNull()
        val age = editor.ageInput.trim().toIntOrNull() ?: Formatters.calculateAgeDays(editor.date)

        val validationError = when {
            customerCode.isEmpty() && customerName.isEmpty() ->
                "Enter a Customer Code or Customer Name."
            amount == null || amount <= 0.0 ->
                "Enter a valid positive Payable Amount."
            else -> null
        }

        if (validationError != null) {
            internalState.update { state ->
                state.copy(editorState = editor.copy(validationError = validationError))
            }
            return
        }

        val record = LedgerRecord(
            rowIndex = editor.editingRowIndex ?: 0,
            date = editor.date,
            age = age.coerceAtLeast(0),
            customerCode = customerCode,
            customerName = customerName,
            type = editor.type,
            account = editor.account,
            payableAmount = amount!!,
            status = editor.status,
        )

        viewModelScope.launch {
            internalState.update { it.copy(isSaving = true) }
            val result = if (editor.isEditMode) {
                service.updateRecord(cfg.execUrl, cfg.spreadsheetId, cfg.sheetName, record)
            } else {
                service.appendRecord(cfg.execUrl, cfg.spreadsheetId, cfg.sheetName, record)
            }

            result.fold(
                onSuccess = {
                    internalState.update { it.copy(isSaving = false, editorState = null) }
                    refreshRecords(silent = true)
                    val msg = if (editor.isEditMode) {
                        "Updated row #${record.rowIndex} in Ledger"
                    } else {
                        "Added record to Ledger"
                    }
                    _events.emit(UiEvent.ShowMessage(msg))
                },
                onFailure = { err ->
                    val errMsg = err.message ?: "Failed to save record."
                    internalState.update { state ->
                        state.copy(
                            isSaving = false,
                            editorState = state.editorState?.copy(validationError = errMsg),
                        )
                    }
                    _events.emit(UiEvent.ShowMessage(errMsg, isError = true))
                },
            )
        }
    }

    fun markSettled(record: LedgerRecord) {
        val cfg = configState.value ?: return
        if (cfg.execUrl.isBlank() || record.status == LedgerStatus.SETTLED) return

        viewModelScope.launch {
            internalState.update { it.copy(settlingRowIndex = record.rowIndex) }
            val result = service.settleRecord(
                execUrl = cfg.execUrl,
                spreadsheetId = cfg.spreadsheetId,
                sheetName = cfg.sheetName,
                rowIndex = record.rowIndex,
            )
            result.fold(
                onSuccess = {
                    internalState.update { state ->
                        val updated = state.records.map { item ->
                            if (item.rowIndex == record.rowIndex) {
                                item.copy(status = LedgerStatus.SETTLED)
                            } else {
                                item
                            }
                        }
                        state.copy(settlingRowIndex = null, records = updated)
                    }
                    _events.emit(
                        UiEvent.ShowMessage("Marked ${record.customerName.ifBlank { record.customerCode }} as Settled")
                    )
                },
                onFailure = { err ->
                    internalState.update { it.copy(settlingRowIndex = null) }
                    _events.emit(
                        UiEvent.ShowMessage(
                            err.message ?: "Failed to mark record settled.",
                            isError = true,
                        )
                    )
                },
            )
        }
    }

    private fun filterRecords(
        records: List<LedgerRecord>,
        query: String,
        category: CategoryFilter,
        showSettled: Boolean,
    ): List<LedgerRecord> {
        val normalizedQuery = query.trim().lowercase()
        return records.filter { record ->
            val matchesStatus = showSettled || record.status == LedgerStatus.ACTIVE
            val matchesCategory = category.account == null || record.account == category.account
            val matchesQuery = normalizedQuery.isEmpty() ||
                record.customerCode.lowercase().contains(normalizedQuery) ||
                record.customerName.lowercase().contains(normalizedQuery)
            matchesStatus && matchesCategory && matchesQuery
        }
    }
}
