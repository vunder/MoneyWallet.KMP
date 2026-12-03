package ru.alexeystarchikov.moneywallet.dataImport

import ru.alexeystarchikov.moneywallet.csv.readCsvRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class XlsxPartsReaderTest {
    private val parts = mapOf(
        "xl/workbook.xml" to """<workbook><sheets><sheet name="Data" sheetId="2" r:id="rId7"/><sheet name="Other" sheetId="1" r:id="rId1"/></sheets></workbook>""",
        "xl/_rels/workbook.xml.rels" to """<Relationships><Relationship Id="rId1" Target="worksheets/sheet1.xml"/><Relationship Id="rId7" Target="/xl/worksheets/sheet2.xml"/></Relationships>""",
        "xl/sharedStrings.xml" to """<sst><si><t>Date</t></si><si><r><t>Amount, </t></r><r><t xml:space="preserve">RUB</t></r></si><si><t>Tom &amp; &quot;Jerry&quot; &#1046;</t></si></sst>""",
        "xl/styles.xml" to """<styleSheet><numFmts count="1"><numFmt numFmtId="164" formatCode="dd\.mm\.yyyy\ hh:mm"/></numFmts><cellXfs count="4"><xf numFmtId="0"/><xf numFmtId="14"/><xf numFmtId="164"/><xf numFmtId="2"/></cellXfs></styleSheet>""",
        "xl/worksheets/sheet1.xml" to """<worksheet><sheetData><row r="1"><c r="A1" t="inlineStr"><is><t>wrong sheet</t></is></c></row></sheetData></worksheet>""",
        "xl/worksheets/sheet2.xml" to """<worksheet><sheetData>
            <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="D1" t="inlineStr"><is><t>Note</t></is></c></row>
            <row r="3"><c r="A3" s="2"><v>46086.588298611111</v></c><c r="B3" s="3"><v>-12.5</v></c><c r="C3"><v>1E-3</v></c><c r="D3" t="s"><v>2</v></c></row>
            <row r="4"><c r="A4" s="1"><v>46086</v></c><c r="B4" t="str"><f>A1</f><v>Date</v></c><c r="C4" t="b"><v>1</v></c><c r="D4"/></row>
            <row r="5" spans="1:4"/>
            <row r="6"><c r="A6" t="e"><v>#DIV/0!</v></c><c r="B6" t="d"><v>2026-03-05T14:07:09</v></c></row>
        </sheetData></worksheet>""",
    )

    @Test
    fun readsFirstSheetIntoCsvRecords() {
        val csv = xlsxPartsToCsv { parts[it] }

        assertEquals(listOf("Date", "Amount, RUB", "", "Note"), csv.readCsvRecord())
        assertEquals(listOf("05.03.2026 14:07:09", "-12.5", "0.001", "Tom & \"Jerry\" Ж"), csv.readCsvRecord())
        assertEquals(listOf("05.03.2026 00:00:00", "Date", "true", ""), csv.readCsvRecord())
        assertEquals(listOf(""), csv.readCsvRecord()) // POI keeps styled empty rows as empty records
        assertEquals(listOf("", "05.03.2026 14:07:09"), csv.readCsvRecord())
        assertNull(csv.readCsvRecord())
    }
}
