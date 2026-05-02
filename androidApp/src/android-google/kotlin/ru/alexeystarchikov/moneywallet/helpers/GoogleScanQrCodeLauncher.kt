package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import androidx.fragment.app.FragmentActivity
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger

class GoogleScanQrCodeLauncher(
    private val context: Context,
    private val crashLogger: CrashLogger
) : ScanQrCodeLauncher {
    override fun startScanQrCode() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_AZTEC,
            )
            .build()
        if (((context as? AndroidApp)?.activity as? FragmentActivity) == null) {
            crashLogger.d(
                "GoogleScanQrCodeLauncher.startScanQrCode",
                "Necessary activity is null",
                mapOf(
                    "context" to context.javaClass.name,
                    "context.activity" to ((context as? AndroidApp)?.activity?.javaClass?.name
                        ?: ""),
                    "FragmentActivity" to (((context as? AndroidApp)?.activity as? FragmentActivity)?.javaClass?.name
                        ?: ""),
                )
            )
            return
        }
        val activity = context.activity as FragmentActivity
        val scanner = GmsBarcodeScanning.getClient(activity, options)
        GmsCodeScannerWrapper(activity, scanner, crashLogger).start()
    }
}
