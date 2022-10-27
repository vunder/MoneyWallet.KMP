package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import androidx.fragment.app.FragmentActivity
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

fun startScanQrCode(activity: FragmentActivity) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_QR_CODE,
            Barcode.FORMAT_DATA_MATRIX,
            Barcode.FORMAT_AZTEC,
        )
        .build()
    val scanner = GmsBarcodeScanning.getClient(activity, options)
    scanner.startScan()
        .addOnSuccessListener { barcode ->
            ScannerHelper.processScanResult(activity, barcode.rawValue)
        }
        .addOnFailureListener { e ->
            CrashesHelper.logError(e, "Google scan")
            Snackbar.make(
                activity.findViewById(android.R.id.content),
                "Error while starting QR-code scan (${e.message}). Please contact support",
                Snackbar.LENGTH_LONG
            ).show()
        }
}

fun onScanActivityResult(activity: Activity, requestCode: Int, resultCode: Int, data: Intent?) {
}
