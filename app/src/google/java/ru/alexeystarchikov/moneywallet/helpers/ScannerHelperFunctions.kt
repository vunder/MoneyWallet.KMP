package ru.alexeystarchikov.moneywallet.helpers

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus

fun startScanQrCode(activity: FragmentActivity) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_QR_CODE,
            Barcode.FORMAT_DATA_MATRIX,
            Barcode.FORMAT_AZTEC,
        )
        .build()
    val scanner = GmsBarcodeScanning.getClient(activity, options)
    GmsCodeScannerWrapper(activity, scanner).start()
}

class GmsCodeScannerWrapper(
    private val activity: FragmentActivity,
    private val scanner: GmsBarcodeScanner
) : OnSuccessListener<Barcode>, OnFailureListener {
    private var errorCounter = 0
    private var mLauncher: ActivityResultLauncher<String>? = null
    private var mCameraAsked = false

    fun start() {
        scanner.startScan()
            .addOnFailureListener(this)
            .addOnSuccessListener(this)
    }

    override fun onFailure(e: Exception) {
        Log.e("", "GmsCodeScannerWrapper.onFailure: $e")
        if (e is MlKitException) {
            when (e.errorCode) {
                MlKitException.CODE_SCANNER_CAMERA_PERMISSION_NOT_GRANTED -> {
                    if (!mCameraAsked) {
                        mCameraAsked = true
                        mLauncher =
                            activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
                                mLauncher?.unregister()
                                if (it) start()
                            }
                        mLauncher?.launch(Manifest.permission.CAMERA)
                    }
                    return
                }
            }
        }

        ++errorCounter
        if (errorCounter == 1 && (e as? MlKitException)?.errorCode == MlKitException.INTERNAL) {
            // Trying to install module
            val moduleInstallClient = ModuleInstall.getClient(activity)
            val moduleInstallRequest =
                ModuleInstallRequest.newBuilder()
                    .addApi(scanner)
                    // Add more APIs if you would like to request multiple optional modules.
                    // .addApi(...)
                    // Set the listener if you need to monitor the download progress.
                    // .setListener(listener)
                    .build()
            moduleInstallClient
                .installModules(moduleInstallRequest)
                .addOnSuccessListener {
                    if (it.areModulesAlreadyInstalled()) {
                        activity.lifecycleScope.launch {
                            delay(300)
                            start()
                        }
                    }
                }
                .addOnFailureListener {
                    // Handle failure…
                    CrashesHelper.logError(e, "GmsCodeScannerWrapper.GoogleScan.InstallModule")
                    Snackbar.make(
                        activity.findViewById(android.R.id.content),
                        "Error while installing QR-code scan module (${e.message}). Please contact support",
                        Snackbar.LENGTH_LONG
                    ).show()
                }

            return
        }
        if (errorCounter >= 3) {
            val props = mutableMapOf<String, String>()
            if (e is MlKitException) {
                props["errorCode"] = e.errorCode.toString()
            }
            CrashesHelper.logError(e, "GmsCodeScannerWrapper.GoogleScan", props)
            Snackbar.make(
                activity.findViewById(android.R.id.content),
                "Error while starting QR-code scan (${e.message}). Please contact support",
                Snackbar.LENGTH_LONG
            ).show()
        } else {
            activity.lifecycleScope.launch {
                delay(300)
                start()
            }
        }
    }

    override fun onSuccess(barcode: Barcode) {
        Log.d("", "GmsCodeScannerWrapper.onSuccess: ${barcode.rawValue}")
        mLauncher?.unregister()
        if (!barcode.rawValue.isNullOrBlank()) {
            GlobalBus.post(barcode.rawValue!!.parseReceipt(), retain = true)
        }
    }
}

fun onScanActivityResult(activity: Activity, requestCode: Int, resultCode: Int, data: Intent?, isProVersion: Boolean) {
}
