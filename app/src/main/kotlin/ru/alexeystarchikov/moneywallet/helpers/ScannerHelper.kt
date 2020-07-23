package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.Fragment
import com.microsoft.appcenter.crashes.Crashes
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.StringUtils
import ru.alexeystarchikov.moneywallet.TransactionActivity
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*

class ScannerHelper {
    companion object {
        const val SCAN_QR_CODE_REQUEST = 999

        fun startScanActivity(fragment: Fragment) {
//                    Intent intent = new Intent(getContext(), ScanQRCodeActivity.class);
//                    startActivity(intent);
            try {
                val intent = Intent("com.google.zxing.client.android.SCAN")
                intent.putExtra("SCAN_MODE", "QR_CODE_MODE") // "PRODUCT_MODE for bar codes
                fragment.activity?.startActivityForResult(intent, SCAN_QR_CODE_REQUEST)
            } catch (e: Exception) {
                val marketUri = Uri.parse("market://details?id=com.google.zxing.client.android")
                val marketIntent = Intent(Intent.ACTION_VIEW, marketUri)
                if (fragment.activity != null) {
                    fragment.startActivity(marketIntent)
                }
            }
        }

        fun processScanResult(fragment: Fragment, requestCode: Int, resultCode: Int, data: Intent) {
            if (requestCode == SCAN_QR_CODE_REQUEST && resultCode == Activity.RESULT_OK) {
                val format = data.getStringExtra("SCAN_RESULT_FORMAT")
                if (format?.toUpperCase(Locale.getDefault())?.compareTo("QR_CODE") == 0) {
                    val content = data.getStringExtra("SCAN_RESULT")?.trim { it <= ' ' }?.replace("\u0000", "")
                    if (!StringUtils.isEmpty(content)) {
                        val receipt = parseReceipt(content!!)
                        if (receipt.hasError()) {
                            AlertDialog.Builder(fragment.requireContext())
                                    .setTitle(R.string.qrcode_error)
                                    .setMessage(receipt.getError(fragment.requireContext()))
                                    .setPositiveButton(R.string.dialog_ok, null)
                                    .show()
                        } else {
                            val sign = if (receipt.type == 1) -1 else 1
                            val transactionIntent = TransactionActivity.newIntent(fragment.context, receipt.date, BigDecimal.valueOf(receipt.amount * sign), content)
                            fragment.startActivity(transactionIntent)
                        }
                    }
                }
            }
        }

        fun parseReceipt(info: String): ReceiptInfo {
            if (!info.contains("&")) {
                val properties: MutableMap<String, String> = HashMap()
                properties["Source"] = "ScannerHelper.parseReceipt"
                properties["Info"] = info
                val exception = Exception("Wrong info")
                exception.stackTrace = Thread.currentThread().stackTrace
                Crashes.trackError(exception, properties, null)
                return ReceiptInfo(R.string.qrcode_error_wrong_data)
            }
            val tokens = StringTokenizer(info, "&")
            val result = ReceiptInfo(date = Calendar.getInstance(Locale.getDefault()).time)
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
                        name.toLowerCase(locale).compareTo("t") == 0 -> {
                            if (value.length > 13) {
                                value = value.substring(0, 13)
                            }
                            val pattern = "yyyyMMdd'T'HHmm"
                            result.date = SimpleDateFormat(pattern, Locale.getDefault()).parse(value, ParsePosition(0))
                        }
                        name.toLowerCase(locale).compareTo("s") == 0 -> {
                            try {
                                result.amount = value.toDouble()
                            } catch (ignored: NumberFormatException) {
                                return ReceiptInfo(R.string.qrcode_error_wrong_amount, value)
                            }
                        }
                        name.toLowerCase(locale).compareTo("fn") == 0 -> {
                            result.fn = value
                        }
                        name.toLowerCase(locale).compareTo("i") == 0 -> {
                            result.fd = value
                        }
                        name.toLowerCase(locale).compareTo("fp") == 0 -> {
                            result.fpd = value
                        }
                        name.toLowerCase(locale).compareTo("n") == 0 -> {
                            result.type = value.toInt()
                        }
                    }
                }
            }
            if (result.date == null) {
                val properties: MutableMap<String, String> = HashMap()
                properties["Source"] = "ScannerHelper.parseReceipt"
                properties["Info"] = info
                val exception = Exception("Date is null")
                exception.stackTrace = Thread.currentThread().stackTrace
                Crashes.trackError(exception, properties, null)
                return ReceiptInfo(R.string.qrcode_error_no_date, info)
            }
            if (StringUtils.isEmpty(result.fn)) {
                val properties: MutableMap<String, String> = HashMap()
                properties["Source"] = "ScannerHelper.parseReceipt"
                properties["Info"] = info
                val exception = Exception("fn is null")
                exception.stackTrace = Thread.currentThread().stackTrace
                Crashes.trackError(exception, properties, null)
                return ReceiptInfo(R.string.qrcode_error_no_fn, info)
            }
            return result
        }
    }
}