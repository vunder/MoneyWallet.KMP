package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import androidx.fragment.app.FragmentActivity
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import ru.alexeystarchikov.moneywallet.AndroidApp

class AndroidScanQrCodeLauncher(private val context: Context) : ScanQrCodeLauncher {
    override fun startScanQrCode() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_AZTEC,
            )
            .build()
        val activity = (context as AndroidApp).activity as FragmentActivity
        val scanner = GmsBarcodeScanning.getClient(activity, options)
        GmsCodeScannerWrapper(activity, scanner).start()
    }
}
