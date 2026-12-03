package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Buffer
import kotlinx.io.readString
import kotlinx.io.write
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.alexeystarchikov.moneywallet.csv.readCsvRecord
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class XlsxToCsvTest {
    @Test
    fun convertsFirstSheetCellsToCsvRecords() {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet()
        sheet.createRow(0).apply {
            createCell(0).setCellValue("Date")
            createCell(1).setCellValue("Amount, RUB")
            createCell(3).setCellValue("Note")
        }
        sheet.createRow(1).apply {
            createCell(0).apply {
                setCellValue(LocalDateTime.of(2026, 3, 5, 14, 7, 9))
                cellStyle = wb.createCellStyle().apply { dataFormat = wb.createDataFormat().getFormat("dd.mm.yyyy") }
            }
            createCell(1).setCellValue(-12.5)
            createCell(2).setCellValue(100.0)
            createCell(3).cellFormula = "B2+C2"
        }
        wb.creationHelper.createFormulaEvaluator().evaluateAll() // Excel saves cached results; mimic that
        wb.createSheet("ignored").createRow(0).createCell(0).setCellValue("x")
        val bytes = ByteArrayOutputStream().also { wb.write(it) }.toByteArray()

        val csv = xlsxToCsv(Buffer().apply { write(bytes) })
        val portable = readZipEntries(bytes).let { entries -> xlsxPartsToCsv { entries[it]?.decodeToString() } }
        assertEquals(csv.peek().readString(), portable.readString()) // iOS reader matches POI

        assertEquals(listOf("Date", "Amount, RUB", "", "Note"), csv.readCsvRecord())
        assertEquals(listOf("05.03.2026 14:07:09", "-12.5", "100", "87.5"), csv.readCsvRecord())
        assertNull(csv.readCsvRecord())
    }
}
