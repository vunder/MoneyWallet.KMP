package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.qrcode_error_no_date
import moneywallet.composeapp.generated.resources.qrcode_error_no_fn
import moneywallet.composeapp.generated.resources.qrcode_error_wrong_amount
import moneywallet.composeapp.generated.resources.qrcode_error_wrong_data
import moneywallet.composeapp.generated.resources.qrcode_error_wrong_sign
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfo

@OptIn(FormatStringsInDatetimeFormats::class)
fun String.parseReceipt(): ReceiptInfo {
    if (!this.contains("&"))
        return ReceiptInfo.Error(Res.string.qrcode_error_wrong_data)

    val tokens = this.split('&')
    val result = ReceiptInfo.Success(qr = this, date = currentLocalDateTime())
    for (token in tokens) {
        val tokenPairs = token.split('=')
        if (tokenPairs.isNotEmpty()) {
            val name = tokenPairs[0]
            if (tokenPairs.size < 2) {
                continue
            }
            var value = tokenPairs[1]
            if (name.isBlank()) {
                continue
            }
            when {
                name.lowercase().compareTo("t") == 0 -> {
                    if (value.length > 13) {
                        value = value.substring(0, 13)
                    }
                    val pattern = "yyyyMMdd'T'HHmm"
                    val format = LocalDateTime.Format { byUnicodePattern(pattern) }
                    result.date = format.parseOrNull(value)
                        ?: return ReceiptInfo.Error(Res.string.qrcode_error_no_date, value)
                }

                name.lowercase().compareTo("s") == 0 -> {
                    try {
                        result.amount = value.toDouble()
                    } catch (ignored: NumberFormatException) {
                        return ReceiptInfo.Error(Res.string.qrcode_error_wrong_amount, value)
                    }
                }

                name.lowercase().compareTo("fn") == 0 -> {
                    result.fn = value
                }

                name.lowercase().compareTo("i") == 0 -> {
                    result.fd = value
                }

                name.lowercase().compareTo("fp") == 0 -> {
                    result.fpd = value
                }

                name.lowercase().compareTo("n") == 0 -> {
                    try {
                        result.type = value.trim().toInt()
                    } catch (ex: Exception) {
//                        KoinPlatform.getKoin().get<CrashLogger>().logError(
//                            ex,
//                            "parseReceipt.type_value",
//                            mutableMapOf("input" to this, "n_value" to "`${value}`")
//                        )
                        return ReceiptInfo.Error(Res.string.qrcode_error_wrong_sign, value)
                    }
                }
            }
        }
    }
    if (result.fn.isBlank())
        return ReceiptInfo.Error(Res.string.qrcode_error_no_fn, this)

    return result
}
