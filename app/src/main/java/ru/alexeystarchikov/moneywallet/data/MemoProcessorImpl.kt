package ru.alexeystarchikov.moneywallet.data

import android.content.Context
import dagger.hilt.android.qualifiers.ActivityContext
import dagger.hilt.android.qualifiers.ApplicationContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern
import javax.inject.Inject

class MemoProcessorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : MemoProcessor {
    override fun processTemplates(input: String?, date: Date): String? {
        if (input.isNullOrBlank()) {
            return null
        }
        var result = input
        result = Pattern
            .compile(String.format("\\{(DATE|%s)\\}", context.getString(R.string.template_date)), Pattern.CASE_INSENSITIVE)
            .matcher(result)
            .replaceAll(DateFormat.getDateInstance().format(date))
        result = Pattern
            .compile(String.format("\\{(TIME|%s)\\}", context.getString(R.string.template_time)), Pattern.CASE_INSENSITIVE)
            .matcher(result!!)
            .replaceAll(DateFormat.getTimeInstance(DateFormat.SHORT).format(date))
        val template = String.format("\\{(DAY|MONTH|YEAR|%s|%s|%s)\\s*([+-]?)\\s*(\\d*)\\}",
            context.getString(R.string.template_day),
            context.getString(R.string.template_month),
            context.getString(R.string.template_year)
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
            val pattern = matcher.group(1)?.uppercase(Locale.getDefault())
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = date
            if (pattern == "DAY" || pattern == context.getString(R.string.template_day)) {
                calendar.add(Calendar.DATE, shift)
                replacement = SimpleDateFormat("dd", Locale.getDefault()).format(calendar.time)
            }
            if (pattern == "MONTH" || pattern == context.getString(R.string.template_month)) {
                calendar.add(Calendar.MONTH, shift)
                replacement = SimpleDateFormat("LLLL", Locale.getDefault()).format(calendar.time)
            }
            if (pattern == "YEAR" || pattern == context.getString(R.string.template_year)) {
                calendar.add(Calendar.YEAR, shift)
                replacement = SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.time)
            }
            result = result?.replace(matcher.group(), replacement!!)
        }
        return result
    }
}
