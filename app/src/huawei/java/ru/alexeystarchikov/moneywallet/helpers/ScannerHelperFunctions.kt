package ru.alexeystarchikov.moneywallet.helpers

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.TextUtils
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.hmsscankit.ScanUtil
import com.huawei.hms.ml.scan.HmsScan
import com.huawei.hms.ml.scan.HmsScanAnalyzerOptions
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R

private const val HMS_REQUEST_CODE_SCAN = 54321

fun startScanQrCode(activity: FragmentActivity) {
    val options = HmsScanAnalyzerOptions.Creator()
        .setHmsScanTypes(HmsScan.QRCODE_SCAN_TYPE, HmsScan.DATAMATRIX_SCAN_TYPE)
        .create()
    val scanRequest = ScanUtil.startScan(
        activity,
        HMS_REQUEST_CODE_SCAN,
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
                        HMS_REQUEST_CODE_SCAN,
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

        ScanUtil.CAMERA_INIT_ERROR -> {
            Snackbar.make(
                activity.findViewById(android.R.id.content),
                "Error while starting QR-code scan. Please contact support",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }
}

fun onScanActivityResult(
    activity: Activity,
    requestCode: Int,
    resultCode: Int,
    data: Intent?,
    isProVersion: Boolean
) {
    if (resultCode == Activity.RESULT_OK && requestCode == HMS_REQUEST_CODE_SCAN) {
        val obj: HmsScan? = data?.getParcelableExtra(ScanUtil.RESULT)
        if (obj != null) {
            if (!TextUtils.isEmpty(obj.getOriginalValue())) {
                if (obj.getOriginalValue().isNotBlank()) {
                    GlobalBus.post(obj.getOriginalValue().parseReceipt(), retain = false)
                }
            } else {
                Snackbar.make(
                    activity.findViewById(android.R.id.content),
                    "Error while scanning QR-code. Please contact support",
                    Snackbar.LENGTH_LONG
                )
                    .setAction(R.string.dialog_contact_support) {
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            this.data = Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                            putExtra(
                                Intent.EXTRA_SUBJECT,
                                String.format(
                                    "#MoneyWallet %s support request",
                                    BuildConfig.VERSION_NAME
                                )
                            )
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "App ${BuildConfig.VERSION_NAME}\nAndroid ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} " +
                                        if (isProVersion) "Pro" else "(NoPro)"
                            )
                        }
                        activity.startActivity(Intent.createChooser(emailIntent, "Send email..."))
                    }
                    .show()
            }
        }
    }
}
