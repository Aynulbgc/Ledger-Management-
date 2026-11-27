package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.AppsScriptTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ledgerDataStore: DataStore<Preferences> by preferencesDataStore(name = "sheet_ledger_prefs")

data class ConnectionConfig(
    val execUrl: String = "",
    val spreadsheetId: String = AppsScriptTemplate.DEFAULT_SPREADSHEET_ID,
    val sheetName: String = AppsScriptTemplate.DEFAULT_SHEET_NAME,
) {
    val isConnected: Boolean
        get() = execUrl.isNotBlank()
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val EXEC_URL = stringPreferencesKey("apps_script_exec_url")
        val SPREADSHEET_ID = stringPreferencesKey("spreadsheet_id")
        val SHEET_NAME = stringPreferencesKey("sheet_name")
    }

    val connectionConfig: Flow<ConnectionConfig> = context.ledgerDataStore.data.map { prefs ->
        ConnectionConfig(
            execUrl = prefs[Keys.EXEC_URL]?.trim().orEmpty(),
            spreadsheetId = prefs[Keys.SPREADSHEET_ID]?.trim()?.ifEmpty { null }
                ?: AppsScriptTemplate.DEFAULT_SPREADSHEET_ID,
            sheetName = prefs[Keys.SHEET_NAME]?.trim()?.ifEmpty { null }
                ?: AppsScriptTemplate.DEFAULT_SHEET_NAME,
        )
    }

    suspend fun saveConnection(execUrl: String, spreadsheetId: String, sheetName: String) {
        context.ledgerDataStore.edit { prefs ->
            prefs[Keys.EXEC_URL] = execUrl.trim()
            prefs[Keys.SPREADSHEET_ID] = spreadsheetId.trim().ifEmpty {
                AppsScriptTemplate.DEFAULT_SPREADSHEET_ID
            }
            prefs[Keys.SHEET_NAME] = sheetName.trim().ifEmpty {
                AppsScriptTemplate.DEFAULT_SHEET_NAME
            }
        }
    }

    suspend fun clearConnection() {
        context.ledgerDataStore.edit { prefs ->
            prefs.remove(Keys.EXEC_URL)
        }
    }
}
