package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*

fun String.parseReceipt(): ReceiptInfo {
    if (!this.contains("&")) {
        val properties = mutableMapOf(
                "Source" to "ScannerHelper.parseReceipt",
                "Info" to this
        )
        val exception = Exception("Wrong info")
        exception.stackTrace = Thread.currentThread().stackTrace
        CrashesHelper.logError(exception, properties, ErrorAttachmentLog.attachmentWithText(this, "scan-data.txt"))
        return ReceiptInfo(R.string.qrcode_error_wrong_data)
    }
    val tokens = StringTokenizer(this, "&")
    val result = ReceiptInfo(qr = this, date = Calendar.getInstance(Locale.getDefault()).time)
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
                    SimpleDateFormat(pattern, Locale.getDefault()).parse(value, ParsePosition(0))?.let {
                        result.date = it
                    } ?: run {
//                        val properties: MutableMap<String, String> = HashMap()
//                        properties["Source"] = "ScannerHelper.parseReceipt"
//                        properties["Info"] = this
//                        val exception = Exception("Date is null")
//                        exception.stackTrace = Thread.currentThread().stackTrace
//                        Crashes.trackError(exception, properties, null)
                        return ReceiptInfo(R.string.qrcode_error_no_date, this)
                    }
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
    if (result.fn.isBlank()) {
//        val properties: MutableMap<String, String> = HashMap()
//        properties["Source"] = "ScannerHelper.parseReceipt"
//        properties["Info"] = this
//        val exception = Exception("fn is null")
//        exception.stackTrace = Thread.currentThread().stackTrace
//        Crashes.trackError(exception, properties, null)
        return ReceiptInfo(R.string.qrcode_error_no_fn, this)
    }
    return result
}

object ScannerHelper {
    @JvmStatic
    fun processScanResult(context: Context, resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK) {
//            if (data != null) {
//                val sb = StringBuilder()
//                val bundle = data.extras
//                if (bundle != null) {
//                    for (key in bundle.keySet()) {
//                        sb.append("$key : ${if (bundle[key] != null) bundle[key] else "NULL"}").append("\r\n")
//                    }
//                }
//                AlertDialog.Builder(context)
//                        .setTitle("QR code")
//                        .setMessage(sb.toString())
//                        .setPositiveButton(R.string.dialog_ok, null)
//                        .show()
//            }
            val format = data?.getStringExtra("SCAN_RESULT_FORMAT")
            if (format?.toUpperCase(Locale.getDefault())?.compareTo("QR_CODE") == 0) {
                val content = data.getStringExtra("SCAN_RESULT")?.trim { it <= ' ' }?.replace("\u0000", "")
                if (!content.isNullOrBlank()) {
                    val receipt = content.parseReceipt()
                    if (receipt.hasError()) {
                        AlertDialog.Builder(context)
                                .setTitle(R.string.qrcode_error)
                                .setMessage(receipt.getError(context))
                                .setPositiveButton(R.string.dialog_ok, null)
                                .show()
                    } else {
                        val sign = if (receipt.type == 1) -1 else 1
                        val transactionIntent = TransactionActivity.newIntent(context, receipt.date, BigDecimal.valueOf(receipt.amount * sign), content)
                        context.startActivity(transactionIntent)
                    }
                }
            }
        }
    }

    class ScanQRCodeLifecycleObserver(
            private val registry: ActivityResultRegistry,
            private val scanCodeCallback: ActivityResultCallback<ActivityResult>,
            private val selectMobileService: SelectMobileServiceType
    ) : DefaultLifecycleObserver {
        private lateinit var scanLauncher: ActivityResultLauncher<Intent>

        override fun onCreate(owner: LifecycleOwner) {
            scanLauncher = registry.register(this.javaClass.simpleName + ".ScanQRCode", owner, StartActivityForResult(), scanCodeCallback)
        }

        fun scan() {
            val intent = Intent("com.google.zxing.client.android.SCAN").apply {
                putExtra("SCAN_MODE", "QR_CODE_MODE") // "PRODUCT_MODE for bar codes
            }
            try {
                scanLauncher.launch(intent)
            } catch (e: Exception) {
                selectMobileService(SelectMobileServiceType.Case.Store)
                        .toSingle()
                        .subscribe(
                                {
                                    val prefix = if (it == MobileServiceType.Google) "market" else "appmarket"
                                    val marketUri = Uri.parse("$prefix://details?id=com.google.zxing.client.android")
                                    //appmarket://details?id=
                                    val marketIntent = Intent(Intent.ACTION_VIEW, marketUri)
                                    scanLauncher.launch(marketIntent)
                                },
                                {})
            }
        }
    }
}
