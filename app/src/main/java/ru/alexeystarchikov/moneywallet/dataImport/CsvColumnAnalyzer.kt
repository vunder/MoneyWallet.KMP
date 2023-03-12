package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import java.io.InputStream

class CsvColumnAnalyzer {
    fun analyze(inputStream: InputStream, separator: String, skipFirstRow: Boolean) {
        csvReader { delimiter = separator.first() }.open(inputStream) {
            if (skipFirstRow)
                readNext()
            val headers = readNext()
        }
    }
}
