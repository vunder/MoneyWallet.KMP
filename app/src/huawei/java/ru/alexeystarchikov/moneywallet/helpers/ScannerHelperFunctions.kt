package ru.alexeystarchikov.moneywallet.helpers

import android.Manifest
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.hmsscankit.ScanUtil
import com.huawei.hms.ml.scan.HmsScan
import com.huawei.hms.ml.scan.HmsScanAnalyzerOptions

fun startScanQrCode(activity: FragmentActivity) {
    val options = HmsScanAnalyzerOptions.Creator()
        .setHmsScanTypes(HmsScan.QRCODE_SCAN_TYPE, HmsScan.DATAMATRIX_SCAN_TYPE)
        .create()
    val scanRequest = ScanUtil.startScan(
        activity,
        ScannerHelper.HMS_REQUEST_CODE_SCAN,
        options
    )

    when (scanRequest) {
        ScanUtil.ERROR_NO_CAMERA_PERMISSION, ScanUtil.ERROR_NO_READ_PERMISSION -> {
            var observer: ActivityResultLauncher<Array<String>>? = null
            observer = activity.activityResultRegistry.register(
                "HMS_QR_Code_Scan",
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                if (it.all { x -> x.value }) {
                    ScanUtil.startScan(
                        activity,
                        ScannerHelper.HMS_REQUEST_CODE_SCAN,
                        options
                    )
                } else {
                    Snackbar.make(
                        activity.findViewById(android.R.id.content),
                        "Cannot scan QR-code without CAMERA/READ permissions",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
                observer?.unregister()
            }
            observer.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            )
        }
        ScanUtil.CAMERA_ININT_ERROR -> {
            Snackbar.make(
                activity.findViewById(android.R.id.content),
                "Error while starting QR-code scan. Please contact support",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }
}
