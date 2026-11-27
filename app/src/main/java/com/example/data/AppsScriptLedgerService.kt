package com.example.data

import com.example.model.LedgerAccount
import com.example.model.LedgerRecord
import com.example.model.LedgerStatus
import com.example.model.LedgerType
import com.example.util.CsvParser
import com.example.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class AppsScriptLedgerService {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchPublicSheetRecords(
        spreadsheetId: String,
        sheetName: String,
    ): Result<List<LedgerRecord>> = withContext(Dispatchers.IO) {
        try {
            val cleanId = spreadsheetId.trim()
            if (cleanId.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Spreadsheet ID cannot be empty."))
            }

            val url = "https://docs.google.com/spreadsheets/d/$cleanId/gviz/tq"
                .toHttpUrlOrNull()
                ?.newBuilder()
                ?.addQueryParameter("tqx", "out:csv")
                ?.addQueryParameter("sheet", sheetName.trim().ifEmpty { "Ledger" })
                ?.build()
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid Spreadsheet ID."))

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "text/csv,text/plain,*/*")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = if (response.code == 401 || response.code == 403 || response.code == 404) {
                        "Could not access Google Sheet (HTTP ${response.code}). Share the sheet as 'Anyone with the link → Viewer', or add an Apps Script /exec URL in Sheet Settings."
                    } else {
                        "HTTP ${response.code}: ${response.message}"
                    }
                    return@withContext Result.failure(IOException(hint))
                }

                val trimmed = rawBody.trim()
                if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
                    trimmed.startsWith("<html", ignoreCase = true)
                ) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Google Sheet is private. Set sharing to 'Anyone with the link → Viewer' to read balances directly, or connect an Apps Script /exec URL in Sheet Settings."
                        )
                    )
                }

                Result.success(CsvParser.parseLedgerCsv(rawBody))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRecords(
        execUrl: String,
        spreadsheetId: String,
        sheetName: String,
    ): Result<List<LedgerRecord>> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = execUrl.trim().toHttpUrlOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid Web App URL."))

            val url = baseUrl.newBuilder()
                .addQueryParameter("action", "read")
                .addQueryParameter("spreadsheetId", spreadsheetId)
                .addQueryParameter("sheetName", sheetName)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            val body = executeRequest(request)
            val records = parseRecordsPayload(body)
            Result.success(records)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun appendRecord(
        execUrl: String,
        spreadsheetId: String,
        sheetName: String,
        record: LedgerRecord,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        postAction(
            execUrl = execUrl,
            payload = JSONObject().apply {
                put("action", "append")
                put("spreadsheetId", spreadsheetId)
                put("sheetName", sheetName)
                put("record", recordToJson(record))
            },
        )
    }

    suspend fun updateRecord(
        execUrl: String,
        spreadsheetId: String,
        sheetName: String,
        record: LedgerRecord,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        postAction(
            execUrl = execUrl,
            payload = JSONObject().apply {
                put("action", "update")
                put("spreadsheetId", spreadsheetId)
                put("sheetName", sheetName)
                put("rowIndex", record.rowIndex)
                put("record", recordToJson(record))
            },
        )
    }

    suspend fun settleRecord(
        execUrl: String,
        spreadsheetId: String,
        sheetName: String,
        rowIndex: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        postAction(
            execUrl = execUrl,
            payload = JSONObject().apply {
                put("action", "settle")
                put("spreadsheetId", spreadsheetId)
                put("sheetName", sheetName)
                put("rowIndex", rowIndex)
            },
        )
    }

    private fun postAction(execUrl: String, payload: JSONObject): Result<Unit> {
        return try {
            val url = execUrl.trim().toHttpUrlOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid Web App URL."))

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .header("Accept", "application/json")
                .build()

            val body = executeRequest(request)
            val trimmed = body.trim()
            if (trimmed.startsWith("{")) {
                val json = JSONObject(trimmed)
                if (json.has("ok") && !json.optBoolean("ok", true)) {
                    val err = json.optString("error", "Apps Script returned an error.")
                    return Result.failure(IllegalStateException(err))
                }
                if (json.has("error") && json.optString("error").isNotBlank()) {
                    return Result.failure(IllegalStateException(json.optString("error")))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun executeRequest(request: Request): String {
        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${response.message}")
            }
            val trimmed = rawBody.trim()
            if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
                trimmed.startsWith("<html", ignoreCase = true)
            ) {
                throw IllegalStateException(
                    "Apps Script returned an HTML page instead of JSON. Deploy the Web App with 'Execute as: Me' and 'Who has access: Anyone'."
                )
            }
            return rawBody
        }
    }

    private fun recordToJson(record: LedgerRecord): JSONObject {
        return JSONObject().apply {
            put("Date", record.date)
            put("Age", record.age)
            put("Customer Code", record.customerCode.trim())
            put("Customer Name", record.customerName.trim())
            put("Type", record.type.label)
            put("Account", record.account.label)
            put("Payable Amount", abs(record.payableAmount))
            put("Status", record.status.label)
        }
    }

    private fun parseRecordsPayload(raw: String): List<LedgerRecord> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                if (obj.has("ok") && !obj.optBoolean("ok", true)) {
                    throw IllegalStateException(obj.optString("error", "Failed to read ledger."))
                }
                if (obj.has("error") && obj.optString("error").isNotBlank()) {
                    throw IllegalStateException(obj.optString("error"))
                }
                obj.optJSONArray("records")
                    ?: obj.optJSONArray("data")
                    ?: obj.optJSONArray("rows")
                    ?: JSONArray()
            }
            else -> throw IllegalStateException("Unexpected response format from Apps Script.")
        }

        val result = ArrayList<LedgerRecord>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val rowIndex = item.optInt("rowIndex", i + 2)
            val dateRaw = firstString(item, "Date", "date").ifBlank { Formatters.todayIsoDate() }
            val normalizedDate = normalizeIsoDate(dateRaw)
            val ageVal = if (item.has("Age") || item.has("age")) {
                parseIntSafe(item, "Age", "age")
            } else {
                Formatters.calculateAgeDays(normalizedDate)
            }
            val code = firstString(item, "Customer Code", "customerCode", "code")
            val name = firstString(item, "Customer Name", "customerName", "name")
            val type = LedgerType.fromString(firstString(item, "Type", "type"))
            val account = LedgerAccount.fromString(
                firstString(item, "Account", "account"),
                fallbackType = type,
            )
            val amount = abs(parseDoubleSafe(item, "Payable Amount", "payableAmount", "amount"))
            val status = LedgerStatus.fromString(firstString(item, "Status", "status"))

            result.add(
                LedgerRecord(
                    rowIndex = rowIndex,
                    date = normalizedDate,
                    age = ageVal.coerceAtLeast(0),
                    customerCode = code,
                    customerName = name,
                    type = type,
                    account = account,
                    payableAmount = amount,
                    status = status,
                )
            )
        }
        return result.sortedWith(compareByDescending<LedgerRecord> { it.date }.thenByDescending { it.rowIndex })
    }

    private fun firstString(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val value = obj.opt(k)?.toString()?.trim().orEmpty()
                if (value.isNotEmpty() && value != "null") return value
            }
        }
        return ""
    }

    private fun parseIntSafe(obj: JSONObject, vararg keys: String): Int {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val raw = obj.opt(k)
                when (raw) {
                    is Number -> return raw.toInt()
                    is String -> raw.replace(",", "").trim().toDoubleOrNull()?.let { return it.toInt() }
                }
            }
        }
        return 0
    }

    private fun parseDoubleSafe(obj: JSONObject, vararg keys: String): Double {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val raw = obj.opt(k)
                when (raw) {
                    is Number -> return raw.toDouble()
                    is String -> {
                        val cleaned = raw.replace("৳", "")
                            .replace(",", "")
                            .replace("BDT", "", ignoreCase = true)
                            .trim()
                        cleaned.toDoubleOrNull()?.let { return it }
                    }
                }
            }
        }
        return 0.0
    }

    private fun normalizeIsoDate(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
            trimmed.substring(0, 10)
        } else {
            Formatters.todayIsoDate()
        }
    }
}
