package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import java.io.InputStream

class CsvColumnAnalyzer {
    fun hasHeaders(
        inputStream: InputStream,
        separator: String
    ): Boolean {
        val fields = mutableListOf<DataField>()
        val headers = mutableListOf<String>()
        csvReader { delimiter = separator.first() }.open(inputStream) {
            headers.addAll(readNext()!!)
            for ((index, value) in headers.withIndex()) {
                val field = try {
                    DataField.valueOf(value)
                } catch (ex: Throwable) {
                    DataField.Ignore
                }
                fields.add(field)
            }
        }
        return fields.size > (headers.size / 2.0)
    }

    fun analyzeColumns(
        inputStream: InputStream,
        separator: String,
        skipFirstRow: Boolean
    ): List<FieldPositionInfo> {
        val result = mutableListOf<FieldPositionInfo>()
        csvReader { delimiter = separator.first() }.open(inputStream) {
            if (skipFirstRow)
                readNext()
            val headers = readNext()!!
            for ((index, value) in headers.withIndex()) {
                val field = try {
                    val fld = DataField.valueOf(value)
                    if (result.find { it.field == fld } == null)
                        fld
                    else
                        DataField.Ignore
                } catch (ex: Throwable) {
                    DataField.Ignore
                }
                result.add(FieldPositionInfo(index + 1, field, value))
            }
        }
        return result
    }

    fun analyzeAccounts(
        inputStream: InputStream,
        separator: String,
        skipFirstRow: Boolean,
        fields: List<FieldPositionInfo>
    ):List<ImportAccountInfo> {
        val result = mutableListOf<ImportAccountInfo>()
        csvReader { delimiter = separator.first() }.open(inputStream) {
            if (skipFirstRow)
                readNext()

            while (true) {
                val line = readNext() ?: break
            }
        }
        return result
    }
}
