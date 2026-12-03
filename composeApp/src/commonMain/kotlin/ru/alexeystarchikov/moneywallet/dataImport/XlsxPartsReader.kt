package ru.alexeystarchikov.moneywallet.dataImport

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.plus
import kotlinx.datetime.DatePeriod
import kotlinx.io.Buffer
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.csv.writeCsvRecord
import kotlin.math.roundToLong

/**
 * Converts the first sheet of an .xlsx into CSV records, same output as the POI-based reader.
 * [part] returns a zip entry's text by path (e.g. "xl/workbook.xml"), or null if absent.
 * shortcut: regex over XML, enough for files Excel/LibreOffice/Google Sheets write; upgrade to a real XML parser if odd files fail.
 */
fun xlsxPartsToCsv(part: (String) -> String?): Source {
    val workbook = part("xl/workbook.xml") ?: error("Not an xlsx: xl/workbook.xml missing")
    val sheetRelId = Regex("""<sheet\b[^>]*\br:id="([^"]+)"""").find(workbook)?.groupValues?.get(1)
        ?: error("xlsx has no sheets")
    val target = Regex("""<Relationship\b[^>]*>""").findAll(part("xl/_rels/workbook.xml.rels").orEmpty())
        .map { it.value }.first { attr(it, "Id") == sheetRelId }.let { attr(it, "Target")!! }
    val sheet = part(if (target.startsWith("/")) target.drop(1) else "xl/$target") ?: error("Sheet $target missing")

    val sharedStrings = elements(part("xl/sharedStrings.xml").orEmpty(), "si").map(::text).toList()
    val dateStyles = dateStyleIndexes(part("xl/styles.xml").orEmpty())
    val date1904 = Regex("""date1904="(1|true)"""").containsMatchIn(workbook)

    val out = Buffer()
    for (row in elements(sheet, "row")) {
        val cells = mutableListOf<String>()
        for (cell in Regex("""<c\b([^>]*?)(/>|>([\s\S]*?)</c>)""").findAll(row)) {
            val attrs = cell.groupValues[1]
            val column = columnIndex(attr(attrs, "r")) ?: cells.size
            while (cells.size < column) cells += ""
            cells += cellText(attrs, cell.groupValues[3], sharedStrings, dateStyles, date1904)
        }
        out.writeCsvRecord(cells)
    }
    return out
}

private fun cellText(attrs: String, body: String, shared: List<String>, dateStyles: Set<Int>, date1904: Boolean): String {
    val value = elements(body, "v").firstOrNull()?.let(::unescape)
    return when (attr(attrs, "t")) {
        "s" -> value?.toIntOrNull()?.let(shared::getOrNull).orEmpty()
        "inlineStr" -> elements(body, "is").firstOrNull()?.let(::text).orEmpty()
        "b" -> (value == "1").toString().takeIf { value != null }.orEmpty()
        "str" -> value.orEmpty()
        "e" -> "" // like POI: #DIV/0! etc. are not data
        "d" -> value?.let { (if ('T' in it) LocalDateTime.parse(it) else LocalDate.parse(it).atTime(0, 0)).format(dateFormat) }.orEmpty()
        else -> when {
            value.isNullOrEmpty() -> ""
            attr(attrs, "s")?.toIntOrNull() in dateStyles -> excelDate(value.toDouble(), date1904)
            else -> BigDecimal.parseString(value).toPlainString()
        }
    }
}

// Matches CsvDataImporter's long-year format
private val dateFormat = LocalDateTime.Format {
    day(); char('.'); monthNumber(); char('.'); year(); char(' ')
    hour(); char(':'); minute(); char(':'); second()
}

private fun excelDate(serial: Double, date1904: Boolean): String {
    val seconds = (serial * 86_400).roundToLong()
    val epoch = if (date1904) LocalDate(1904, 1, 1) else LocalDate(1899, 12, 30)
    val date = epoch.plus(DatePeriod(days = (seconds / 86_400).toInt()))
    val s = (seconds % 86_400).toInt()
    return LocalDateTime(date.year, date.month, date.day, s / 3600, s / 60 % 60, s % 60).format(dateFormat)
}

/** Indexes into cellXfs whose number format is a date, like POI's DateUtil.isADateFormat. */
private fun dateStyleIndexes(styles: String): Set<Int> {
    val customDates = Regex("""<numFmt\b[^>]*>""").findAll(styles).map { it.value }
        .filter { isDateFormat(unescape(attr(it, "formatCode").orEmpty())) }
        .mapNotNull { attr(it, "numFmtId")?.toIntOrNull() }.toSet()
    val xfs = elements(styles, "cellXfs").firstOrNull() ?: return emptySet()
    return Regex("""<xf\b[^>]*>""").findAll(xfs).withIndex()
        .filter { (_, xf) -> attr(xf.value, "numFmtId")?.toIntOrNull()?.let { it in 14..22 || it in 45..47 || it in customDates } == true }
        .map { it.index }.toSet()
}

private fun isDateFormat(code: String): Boolean =
    code.replace(Regex("""\\.|"[^"]*"|\[[^\]]*]"""), "").lowercase().let { f -> f != "general" && f.any { it in "dmyhs" } }

private fun columnIndex(ref: String?): Int? =
    ref?.takeWhile { it.isLetter() }?.takeIf { it.isNotEmpty() }?.fold(0) { acc, c -> acc * 26 + (c.uppercaseChar() - 'A' + 1) }?.minus(1)

private fun attr(tag: String, name: String): String? =
    Regex("""(?:^|\s)$name="([^"]*)"""").find(tag)?.groupValues?.get(1)

/** Inner XML of each <tag>…</tag> (self-closing tags yield ""). */
private fun elements(xml: String, tag: String): Sequence<String> =
    Regex("""<$tag(?:\s[^>]*?)?(?:/>|>([\s\S]*?)</$tag>)""").findAll(xml).map { it.groupValues[1] }

/** Concatenated <t> runs, skipping phonetic <rPh> hints. */
private fun text(xml: String): String =
    elements(xml.replace(Regex("""<rPh\b[\s\S]*?</rPh>"""), ""), "t").joinToString("") { unescape(it) }

private fun unescape(s: String): String = s.replace(Regex("""&(#x[0-9a-fA-F]+|#\d+|amp|lt|gt|quot|apos);""")) {
    when (val e = it.groupValues[1]) {
        "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"
        else -> (if (e[1] == 'x') e.drop(2).toInt(16) else e.drop(1).toInt()).let { cp ->
            if (cp > 0xFFFF) ((0xD800 + ((cp - 0x10000) shr 10)).toChar().toString() + (0xDC00 + ((cp - 0x10000) and 0x3FF)).toChar())
            else cp.toChar().toString()
        }
    }
}
