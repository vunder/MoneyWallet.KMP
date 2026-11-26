package ru.alexeystarchikov.moneywallet.csv

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals

class CsvTest {
    private fun source(text: String) = Buffer().apply { writeString(text) }

    @Test
    fun readsPlainQuotedEscapedAndMultilineFields() = runTest {
        val rows = source("a;b;c\r\n\"x;y\";\"he said \"\"hi\"\"\";\"line1\nline2\"\n;;\n")
            .csvRecords(';').toList()
        assertEquals(
            listOf(
                listOf("a", "b", "c"),
                listOf("x;y", "he said \"hi\"", "line1\nline2"),
                listOf("", "", ""),
            ),
            rows,
        )
    }

    @Test
    fun stripsUtf8Bom() {
        val source = source("\uFEFFa,b\n1,2\n")
        assertEquals(listOf("a", "b"), source.readCsvRecord())
        assertEquals(listOf("1", "2"), source.readCsvRecord())
    }

    @Test
    fun emptySourceHasNoRecords() = runTest {
        assertEquals(emptyList(), source("").csvRecords().toList())
    }

    @Test
    fun writerRoundTripsThroughReader() = runTest {
        val rows = listOf(
            listOf("plain", "with;delim", "with \"quote\"", "multi\nline", ""),
            listOf("1", "2", "3", "4", "5"),
        )
        val buffer = Buffer()
        rows.forEach { buffer.writeCsvRecord(it, ';') }
        assertEquals(
            "plain;\"with;delim\";\"with \"\"quote\"\"\";\"multi\nline\";\n1;2;3;4;5\n",
            buffer.copy().readString(),
        )
        assertEquals(rows, buffer.csvRecords(';').toList())
    }
}
