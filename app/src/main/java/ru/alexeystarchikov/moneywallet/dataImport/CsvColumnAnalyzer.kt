package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import java.io.InputStream

class CsvColumnAnalyzer {
    fun analyze(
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
}
