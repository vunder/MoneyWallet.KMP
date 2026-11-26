package ru.alexeystarchikov.moneywallet.csv

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.readLine
import kotlinx.io.writeString

/**
 * Streams RFC 4180 records one by one; the collector may suspend (e.g. DB calls) between records.
 * Reads are blocking, so apply `flowOn(Dispatchers.IO)` for file/network sources.
 * shortcut: line breaks inside quoted fields are normalized to "\n", upgrade if CRLF must be preserved.
 */
fun Source.csvRecords(delimiter: Char = ','): Flow<List<String>> = flow {
    while (true) emit(readCsvRecord(delimiter) ?: break)
}

/** Reads one record (may span several lines when a quoted field contains line breaks), or null at EOF. */
fun Source.readCsvRecord(delimiter: Char = ','): List<String>? {
    // UTF-8 BOM only appears at file start; stateless strip keeps peek()-then-read callers working
    var line = readLine()?.removePrefix("\uFEFF") ?: return null
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    while (true) {
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && line.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == delimiter -> { fields += field.toString(); field.clear() }
                else -> field.append(c)
            }
            i++
        }
        if (!inQuotes) break
        field.append('\n')
        line = readLine() ?: break // unterminated quote at EOF: keep what we have
    }
    fields += field.toString()
    return fields
}

/** Writes one record, quoting only fields that need it. */
fun Sink.writeCsvRecord(fields: List<String>, delimiter: Char = ',') {
    writeString(fields.joinToString(delimiter.toString()) { it.escapeCsv(delimiter) })
    writeString("\n")
}

private fun String.escapeCsv(delimiter: Char): String =
    if (any { it == delimiter || it == '"' || it == '\n' || it == '\r' }) "\"${replace("\"", "\"\"")}\"" else this
