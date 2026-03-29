package ru.alexeystarchikov.moneywallet.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import kotlinx.datetime.plus
import moneywallet.transactions_kit.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.template_date
import moneywallet.transactions_kit.generated.resources.template_day
import moneywallet.transactions_kit.generated.resources.template_month
import moneywallet.transactions_kit.generated.resources.template_time
import moneywallet.transactions_kit.generated.resources.template_year
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider

class MemoProcessorImpl(private val resourceProvider: StringResourceProvider) : MemoProcessor {
    override suspend fun processTemplates(input: String?, date: LocalDateTime): String? {
        if (input.isNullOrBlank()) {
            return null
        }
        var result = input
        result =
            Regex(
                "\\{(DATE|${resourceProvider.get(Res.string.template_date)})\\}",
                RegexOption.IGNORE_CASE
            )
                .replace(result, date.date.toString())
        result =
            Regex(
                "\\{(TIME|${resourceProvider.get(Res.string.template_time)})\\}",
                RegexOption.IGNORE_CASE
            )
                .replace(result, date.time.toString())
        val template =
            "\\{(DAY|MONTH|YEAR|${resourceProvider.get(Res.string.template_day)}|${
                resourceProvider.get(
                    Res.string.template_month
                )
            }|${
                resourceProvider.get(Res.string.template_year)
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
            val pattern = matcher.groupValues[1]
            var calendar = date.date
            if (pattern.equals("DAY", true)
                || pattern.equals(resourceProvider.get(Res.string.template_day), true)
            ) {
                calendar = calendar.plus(shift, DateTimeUnit.DAY)
                replacement = calendar.day.toString()
            }
            if (pattern.equals("MONTH", true)
                || pattern.equals(resourceProvider.get(Res.string.template_month), true)
            ) {
                calendar = calendar.plus(shift, DateTimeUnit.MONTH)
                replacement = currentPlatform.getMonthNames()[calendar.month.number - 1]
            }
            if (pattern.equals("YEAR", true)
                || pattern.equals(resourceProvider.get(Res.string.template_year), true)
            ) {
                calendar = calendar.plus(shift, DateTimeUnit.YEAR)
                replacement = calendar.year.toString()
            }
            result = result?.replace(matcher.value, replacement!!)
        }

        return result
    }
}
