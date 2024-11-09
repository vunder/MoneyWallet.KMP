package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.R
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.StringTokenizer

fun String.parseReceipt(): ReceiptInfo {
    if (!this.contains("&"))
        return ReceiptInfo.Error(R.string.qrcode_error_wrong_data)

    val tokens = StringTokenizer(this, "&")
    val result =
        ReceiptInfo.Success(qr = this, date = currentLocalDateTime())
    val locale = Locale.getDefault()
    while (tokens.hasMoreTokens()) {
        val tokenPairs = StringTokenizer(tokens.nextToken(), "=")
        if (tokenPairs.hasMoreTokens()) {
            val name = tokenPairs.nextToken()
            if (!tokenPairs.hasMoreElements()) {
                continue
            }
            var value = tokenPairs.nextToken()
            if (name == null) {
                continue
            }
            when {
                name.lowercase(locale).compareTo("t") == 0 -> {
                    if (value.length > 13) {
                        value = value.substring(0, 13)
                    }
                    val pattern = "yyyyMMdd'T'HHmm"
                    SimpleDateFormat(pattern, Locale.getDefault()).parse(value, ParsePosition(0))
                        ?.let {
                            result.date = Instant.fromEpochMilliseconds(it.time)
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                        } ?: run {
                        return ReceiptInfo.Error(R.string.qrcode_error_no_date, this)
                    }
                }

                name.lowercase(locale).compareTo("s") == 0 -> {
                    try {
                        result.amount = value.toDouble()
                    } catch (ignored: NumberFormatException) {
                        return ReceiptInfo.Error(R.string.qrcode_error_wrong_amount, value)
                    }
                }

                name.lowercase(locale).compareTo("fn") == 0 -> {
                    result.fn = value
                }

                name.lowercase(locale).compareTo("i") == 0 -> {
                    result.fd = value
                }

                name.lowercase(locale).compareTo("fp") == 0 -> {
                    result.fpd = value
                }

                name.lowercase(locale).compareTo("n") == 0 -> {
                    try {
                        result.type = value.trim().toInt()
                    } catch (ex: Exception) {
                        CrashesHelper.logError(
                            ex,
                            "parseReceipt.type_value",
                            mutableMapOf("input" to this, "n_value" to "`${value}`")
                        )
                    }
                }
            }
        }
    }
    if (result.fn.isBlank())
        return ReceiptInfo.Error(R.string.qrcode_error_no_fn, this)

    return result
}
