package com.example.util

import com.example.model.LedgerAccount
import com.example.model.LedgerRecord
import com.example.model.LedgerStatus
import com.example.model.LedgerType
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object CsvParser {

    fun parseCsvRows(csvText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        val text = csvText.removePrefix("\uFEFF")
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }

        return rows
    }

    fun parseLedgerCsv(csvText: String): List<LedgerRecord> {
        val rawRows = parseCsvRows(csvText)
        if (rawRows.size <= 1) return emptyList()

        val headers = rawRows.first().map { it.trim().lowercase() }
        val dateIdx = findHeaderIndex(headers, listOf("date"), fallback = 0)
        val ageIdx = findHeaderIndex(headers, listOf("age"), fallback = 1)
        val codeIdx = findHeaderIndex(headers, listOf("customer code", "customercode", "code"), fallback = 2)
        val nameIdx = findHeaderIndex(headers, listOf("customer name", "customername", "name", "party"), fallback = 3)
        val typeIdx = findHeaderIndex(headers, listOf("type", "group"), fallback = 4)
        val accountIdx = findHeaderIndex(headers, listOf("account", "category"), fallback = 5)
        val amountIdx = findHeaderIndex(headers, listOf("payable amount", "amount", "balance"), fallback = 6)
        val statusIdx = findHeaderIndex(headers, listOf("status", "state"), fallback = 7)

        val records = ArrayList<LedgerRecord>(rawRows.size - 1)
        for (rowOffset in 1 until rawRows.size) {
            val row = rawRows[rowOffset]
            if (row.all { it.isBlank() }) continue

            val rawDate = cellAt(row, dateIdx)
            val normalizedDate = normalizeDate(rawDate)
            val rawAge = cellAt(row, ageIdx)
            val age = rawAge.replace(",", "").trim().toDoubleOrNull()?.toInt()
                ?: Formatters.calculateAgeDays(normalizedDate)

            val code = cellAt(row, codeIdx)
            val name = cellAt(row, nameIdx)
            val type = LedgerType.fromString(cellAt(row, typeIdx))
            val account = LedgerAccount.fromString(cellAt(row, accountIdx), fallbackType = type)
            val amount = abs(parseAmount(cellAt(row, amountIdx)))
            val status = LedgerStatus.fromString(cellAt(row, statusIdx).ifBlank { "Active" })

            // Skip completely blank data rows that only have default placeholders
            if (code.isBlank() && name.isBlank() && amount == 0.0) continue

            records.add(
                LedgerRecord(
                    rowIndex = rowOffset + 1,
                    date = normalizedDate,
                    age = age.coerceAtLeast(0),
                    customerCode = code,
                    customerName = name,
                    type = type,
                    account = account,
                    payableAmount = amount,
                    status = status,
                )
            )
        }

        return records.sortedWith(
            compareByDescending<LedgerRecord> { it.date }.thenByDescending { it.rowIndex }
        )
    }

    private fun findHeaderIndex(headers: List<String>, candidates: List<String>, fallback: Int): Int {
        for (candidate in candidates) {
            val idx = headers.indexOfFirst { it == candidate }
            if (idx >= 0) return idx
        }
        return fallback
    }

    private fun cellAt(row: List<String>, index: Int): String {
        return if (index in row.indices) row[index].trim() else ""
    }

    private fun parseAmount(raw: String): Double {
        val cleaned = raw.replace("৳", "")
            .replace(",", "")
            .replace("BDT", "", ignoreCase = true)
            .trim()
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    private fun normalizeDate(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return Formatters.todayIsoDate()
        if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
            return trimmed.substring(0, 10)
        }

        val inputPatterns = listOf("MM/dd/yyyy", "M/d/yyyy", "dd/MM/yyyy", "d/M/yyyy", "yyyy/MM/dd")
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        for (pattern in inputPatterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = parser.parse(trimmed)
                if (parsed != null) return isoFormat.format(parsed)
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return Formatters.todayIsoDate()
    }
}
