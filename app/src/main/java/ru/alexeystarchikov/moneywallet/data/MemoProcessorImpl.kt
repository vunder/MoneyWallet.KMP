package ru.alexeystarchikov.moneywallet.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.toDate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.regex.Pattern
import javax.inject.Inject

class MemoProcessorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : MemoProcessor {
    override fun processTemplates(input: String?, date: LocalDateTime): String? {
        if (input.isNullOrBlank()) {
            return null
        }
        var result = input
        result = Pattern
            .compile(String.format("\\{(DATE|%s)\\}", context.getString(R.string.template_date)), Pattern.CASE_INSENSITIVE)
            .matcher(result)
            .replaceAll(date.date.toString())
        result = Pattern
            .compile(String.format("\\{(TIME|%s)\\}", context.getString(R.string.template_time)), Pattern.CASE_INSENSITIVE)
            .matcher(result!!)
            .replaceAll(date.time.toString())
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
            var calendar = date.date
            if (pattern == "DAY" || pattern == context.getString(R.string.template_day)) {
                calendar = calendar.plus(shift, DateTimeUnit.DAY)
                replacement = calendar.dayOfMonth.toString()
            }
            if (pattern == "MONTH" || pattern == context.getString(R.string.template_month)) {
                calendar = calendar.plus(shift, DateTimeUnit.MONTH)
                val formatter = SimpleDateFormat("LLLL", Locale.getDefault())

                replacement = formatter.format(calendar.atTime(date.time).toDate())
            }
            if (pattern == "YEAR" || pattern == context.getString(R.string.template_year)) {
                calendar = calendar.plus(shift, DateTimeUnit.YEAR)
                replacement = calendar.year.toString()
            }
            result = result?.replace(matcher.group(), replacement!!)
        }
        return result
    }
}
