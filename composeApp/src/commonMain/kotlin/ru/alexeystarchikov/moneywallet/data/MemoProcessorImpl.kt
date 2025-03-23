package ru.alexeystarchikov.moneywallet.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.template_date
import moneywallet.composeapp.generated.resources.template_day
import moneywallet.composeapp.generated.resources.template_month
import moneywallet.composeapp.generated.resources.template_time
import moneywallet.composeapp.generated.resources.template_year
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor

class MemoProcessorImpl : MemoProcessor {
    override suspend fun processTemplates(input: String?, date: LocalDateTime): String? {
        if (input.isNullOrBlank()) {
            return null
        }
        var result = input
        result =
            Regex("\\{(DATE|${getString(Res.string.template_date)})\\}", RegexOption.IGNORE_CASE)
                .replace(result, date.date.toString())
        result =
            Regex("\\{(TIME|${getString(Res.string.template_time)})\\}", RegexOption.IGNORE_CASE)
                .replace(result, date.time.toString())
        val template =
            "\\{(DAY|MONTH|YEAR|${getString(Res.string.template_day)}|${getString(Res.string.template_month)}|${
                getString(
                    Res.string.template_year
                )
            })\\s*([+-]?)\\s*(\\d*)\\}"
        while (true) {
            val matcher = Regex(template, RegexOption.IGNORE_CASE).find(result ?: "")
            if (matcher == null || matcher.groupValues.size <= 2)
                break

            var replacement: String? = ""
            var shift = 0
            if (matcher.groupValues[3].isNotEmpty()) {
                shift = matcher.groupValues[3].toInt()
                if (matcher.groupValues[2] == "-") {
                    shift = -shift
                }
            }
            val pattern = matcher.groupValues[1].uppercase()
            var calendar = date.date
            if (pattern == "DAY" || pattern == getString(Res.string.template_day)) {
                calendar = calendar.plus(shift, DateTimeUnit.DAY)
                replacement = calendar.dayOfMonth.toString()
            }
            if (pattern == "MONTH" || pattern == getString(Res.string.template_month)) {
                calendar = calendar.plus(shift, DateTimeUnit.MONTH)
                replacement = currentPlatform.getMonthNames()[calendar.monthNumber - 1]
            }
            if (pattern == "YEAR" || pattern == getString(Res.string.template_year)) {
                calendar = calendar.plus(shift, DateTimeUnit.YEAR)
                replacement = calendar.year.toString()
            }
            result = result?.replace(matcher.value, replacement!!)
        }

        return result
    }
}
