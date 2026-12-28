package com.kptyagi.bulkwhatsapp.data

import android.content.Context
import android.net.Uri
import com.kptyagi.bulkwhatsapp.model.ContactItem
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicLong

object CsvImporter {

    private val idCounter = AtomicLong(1L)

    fun parseFromUri(context: Context, uri: Uri, defaultCountryCode: String): List<ContactItem> {
        val results = mutableListOf<ContactItem>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                val lines = reader.readLines()
                if (lines.isEmpty()) return emptyList()

                var startIndex = 0
                var phoneIdx = 0
                var nameIdx = 1

                val firstCols = splitCsvLine(lines.first())
                val looksLikeHeader = firstCols.any { col ->
                    val lower = col.lowercase().trim()
                    lower.contains("phone") || lower.contains("number") ||
                        lower.contains("mobile") || lower.contains("name") ||
                        lower.contains("contact")
                }

                if (looksLikeHeader) {
                    startIndex = 1
                    firstCols.forEachIndexed { idx, col ->
                        val lower = col.lowercase().trim()
                        if (lower.contains("phone") || lower.contains("number") || lower.contains("mobile")) {
                            phoneIdx = idx
                        } else if (lower.contains("name")) {
                            nameIdx = idx
                        }
                    }
                }

                for (i in startIndex until lines.size) {
                    val line = lines[i].trim()
                    if (line.isEmpty()) continue
                    val cols = splitCsvLine(line)
                    val rawPhone = cols.getOrNull(phoneIdx).orEmpty()
                    val name = if (nameIdx != phoneIdx) cols.getOrNull(nameIdx).orEmpty().trim() else ""
                    val normalized = normalizePhone(rawPhone, defaultCountryCode) ?: continue
                    results.add(ContactItem(id = idCounter.getAndIncrement(), phone = normalized, name = name))
                }
            }
        }
        return deduplicate(results)
    }

    fun parseFromText(rawText: String, defaultCountryCode: String): List<ContactItem> {
        val results = mutableListOf<ContactItem>()
        rawText.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val parts = splitCsvLine(line)
            val rawPhone = parts.getOrNull(0).orEmpty()
            val name = parts.getOrNull(1).orEmpty().trim()
            val normalized = normalizePhone(rawPhone, defaultCountryCode) ?: return@forEach
            results.add(ContactItem(id = idCounter.getAndIncrement(), phone = normalized, name = name))
        }
        return deduplicate(results)
    }

    fun normalizePhone(raw: String, defaultCountryCode: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 7) return null
        val cc = defaultCountryCode.filter { it.isDigit() }.ifEmpty { "91" }
        return if (digits.length == 10) {
            "$cc$digits"
        } else {
            digits.trimStart('0')
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                (ch == ',' || ch == ';') && !inQuotes -> {
                    tokens.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        tokens.add(current.toString().trim())
        return tokens
    }

    private fun deduplicate(list: List<ContactItem>): List<ContactItem> {
        val seen = mutableSetOf<String>()
        return list.filter { seen.add(it.phone) }
    }
}
