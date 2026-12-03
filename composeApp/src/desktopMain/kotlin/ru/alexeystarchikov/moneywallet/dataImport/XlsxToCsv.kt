package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Buffer
import kotlinx.io.Source
import kotlinx.io.asInputStream
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.alexeystarchikov.moneywallet.csv.writeCsvRecord
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

actual val isXlsxImportSupported = true

// Matches CsvDataImporter's long-year format
private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")

actual fun xlsxToCsv(source: Source): Source = XSSFWorkbook(source.asInputStream()).use { wb ->
    val out = Buffer()
    for (row in wb.getSheetAt(0)) {
        out.writeCsvRecord(List(maxOf(row.lastCellNum.toInt(), 0)) { row.getCell(it)?.text().orEmpty() })
    }
    out
}

private fun Cell.text(): String {
    val type = if (cellType == CellType.FORMULA) cachedFormulaResultType else cellType
    return when (type) {
        CellType.NUMERIC -> if (DateUtil.isCellDateFormatted(this)) localDateTimeCellValue.format(dateFormat)
            else BigDecimal.valueOf(numericCellValue).stripTrailingZeros().toPlainString()
        CellType.STRING -> stringCellValue
        CellType.BOOLEAN -> booleanCellValue.toString()
        else -> ""
    }
}
