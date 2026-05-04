package ru.alexeystarchikov.moneywallet.helpers

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.TextUtils
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import com.huawei.hms.hmsscankit.ScanUtil
import com.huawei.hms.ml.scan.HmsScan
import com.huawei.hms.ml.scan.HmsScanAnalyzerOptions
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent

private const val HMS_REQUEST_CODE_SCAN = 54321

class HuaweiScanQrCodeLauncher(
    private val context: Context
) : ScanQrCodeLauncher {
    override fun startScanQrCode() {
        val options = HmsScanAnalyzerOptions.Creator()
            .setHmsScanTypes(HmsScan.QRCODE_SCAN_TYPE, HmsScan.DATAMATRIX_SCAN_TYPE)
            .create()
        val activity =
            (context.applicationContext as AndroidApp).activity as? FragmentActivity ?: return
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
                        GlobalBus.post(ShowSnackbarMessageEvent("Cannot scan QR-code without CAMERA/READ permissions"))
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
                GlobalBus.post(ShowSnackbarMessageEvent("Error while starting QR-code scan. Please contact support"))
            }
        }
    }
}

fun onScanActivityResult(
    activity: Activity,
    requestCode: Int,
    resultCode: Int,
    data: Intent?
) {
    if (resultCode == Activity.RESULT_OK && requestCode == HMS_REQUEST_CODE_SCAN) {
        val obj: HmsScan? = data?.getParcelableExtra(ScanUtil.RESULT)
        if (obj != null) {
            if (!TextUtils.isEmpty(obj.getOriginalValue())) {
                if (obj.getOriginalValue().isNotBlank()) {
                    GlobalBus.post(obj.getOriginalValue().parseReceipt(), retain = false)
                }
            } else {
                GlobalBus.post(
                    ShowSnackbarMessageEvent(
                        message = "Error while scanning QR-code. Please contact support",
                        action = activity.getString(R.string.dialog_contact_support),
                        onAction = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                this.data = "mailto:".toUri()
                                putExtra(
                                    Intent.EXTRA_EMAIL,
                                    arrayOf("support@money-wallet.net")
                                )
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    String.format(
                                        "#MoneyWallet %s support request",
                                        ru.alexeystarchikov.moneywallet.BuildConfig.VERSION_NAME
                                    )
                                )
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "App ${ru.alexeystarchikov.moneywallet.BuildConfig.VERSION_NAME}\nAndroid ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} "
                                )
                            }
                            activity.startActivity(
                                Intent.createChooser(
                                    emailIntent,
                                    "Send email..."
                                )
                            )
                        }
                    ))
            }
        }
    }
}
