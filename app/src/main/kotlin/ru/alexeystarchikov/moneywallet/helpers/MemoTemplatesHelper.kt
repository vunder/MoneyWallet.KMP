package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import ru.alexeystarchikov.moneywallet.R
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern

object MemoTemplatesHelper {
    fun containsTemplate(content: Context, input: String): Boolean {
        val template = String.format("\\{(DAY|MONTH|YEAR|%s|%s|%s)\\s*([+-]?)\\s*(\\d*)\\}",
                content.getString(R.string.template_day),
                content.getString(R.string.template_month),
                content.getString(R.string.template_year)
        )
        return Pattern.compile(template, Pattern.CASE_INSENSITIVE).matcher(input).matches()
    }

    @JvmStatic
    fun processTemplates(content: Context, input: String?, date: Date): String? {
        if (input.isNullOrBlank()) {
            return null
        }
        var result = input
        result = Pattern
                .compile(String.format("\\{(DATE|%s)\\}", content.getString(R.string.template_date)), Pattern.CASE_INSENSITIVE)
                .matcher(result)
                .replaceAll(DateFormat.getDateInstance().format(date))
        result = Pattern
                .compile(String.format("\\{(TIME|%s)\\}", content.getString(R.string.template_time)), Pattern.CASE_INSENSITIVE)
                .matcher(result!!)
                .replaceAll(DateFormat.getTimeInstance(DateFormat.SHORT).format(date))
        val template = String.format("\\{(DAY|MONTH|YEAR|%s|%s|%s)\\s*([+-]?)\\s*(\\d*)\\}",
                content.getString(R.string.template_day),
                content.getString(R.string.template_month),
                content.getString(R.string.template_year)
        )
        val matcher = Pattern.compile(template, Pattern.CASE_INSENSITIVE).matcher(result!!)
        while (matcher.find() && matcher.groupCount() > 2) {
            var replacement: String? = ""
            var shift = 0
            if (matcher.group(3)?.isNotEmpty() == true) {
                shift = matcher.group(3)?.toInt() ?: 0
                if (matcher.group(2) == "-") {
                    shift = -shift
                }
            }
            val pattern = matcher.group(1)?.toUpperCase(Locale.getDefault())
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = date
            if (pattern == "DAY" || pattern == content.getString(R.string.template_day)) {
                calendar.add(Calendar.DATE, shift)
                replacement = SimpleDateFormat("dd", Locale.getDefault()).format(calendar.time)
            }
            if (pattern == "MONTH" || pattern == content.getString(R.string.template_month)) {
                calendar.add(Calendar.MONTH, shift)
                replacement = SimpleDateFormat("MMMM", Locale.getDefault()).format(calendar.time)
            }
            if (pattern == "YEAR" || pattern == content.getString(R.string.template_year)) {
                calendar.add(Calendar.YEAR, shift)
                replacement = SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.time)
            }
            result = result?.replace(matcher.group(), replacement!!)
        }
        return result
    }
}
