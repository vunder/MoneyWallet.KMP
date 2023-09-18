package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*

fun String.parseReceipt(): ReceiptInfo {
    if (!this.contains("&"))
        return ReceiptInfo.Error(R.string.qrcode_error_wrong_data)

    val tokens = StringTokenizer(this, "&")
    val result =
        ReceiptInfo.Success(qr = this, date = Calendar.getInstance(Locale.getDefault()).time)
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
                            result.date = it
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

object ScannerHelper {
    const val HMS_REQUEST_CODE_SCAN = 54321

    fun processScanResult(context: Context, content: String?) {
        if (content.isNullOrBlank())
            return

        val receipt = content.parseReceipt()
        if (receipt is ReceiptInfo.Error) {
            AlertDialog.Builder(context)
                .setTitle(R.string.qrcode_error)
                .setMessage(receipt.getError(context))
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
        } else {
            val sign = if (receipt.type == 1) -1 else 1
            val transactionIntent = TransactionActivity.newIntent(
                context,
                receipt.date,
                BigDecimal.valueOf(receipt.amount * sign),
                content
            )
            transactionIntent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            context.startActivity(transactionIntent)
        }
    }
}
