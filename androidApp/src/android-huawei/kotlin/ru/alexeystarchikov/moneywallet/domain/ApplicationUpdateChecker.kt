package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import android.app.Application
import android.content.Intent
import com.huawei.hms.jos.AppUpdateClient
import com.huawei.hms.jos.JosApps
import com.huawei.updatesdk.service.appmgr.bean.ApkUpgradeInfo
import com.huawei.updatesdk.service.otaupdate.AppUpdateActivity
import com.huawei.updatesdk.service.otaupdate.CheckUpdateCallBack
import com.huawei.updatesdk.service.otaupdate.UpdateKey
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference

class ApplicationUpdateChecker(
    application: Application
) : AppUpdateCheck {
    // The SDK shows its dialog as a separate activity and keeps the callback only weakly,
    // so the callback can't be relied on to tell that the dialog was closed
    private val updateDialogTracker = ActivityOpenTracker(AppUpdateActivity::class.java)
        .also(application::registerActivityLifecycleCallbacks)

    override val updateDialogOpen: StateFlow<Boolean> = updateDialogTracker.isOpen

    override suspend fun checkForUpdate(activity: Activity) {
        val client: AppUpdateClient = JosApps.getAppUpdateClient(activity)
        client.checkAppUpdate(activity, UpdateCallBack(client, activity))
    }

    private class UpdateCallBack(
        private val client: AppUpdateClient,
        apiActivity: Activity
    ) : CheckUpdateCallBack {
        private val weakActivity: WeakReference<Activity> = WeakReference(apiActivity)

        override fun onUpdateInfo(intent: Intent?) {
            if (intent == null)
                return

            val apiActivity = weakActivity.get()
//            // Obtain the update status code. Default_value indicates the default return code when status cannot be obtained, which is determined by the app.
//            val status: Int =
//                intent.getIntExtra(UpdateKey.STATUS, DeltaRecord.DEFAULT_VALUE.toInt())
//            // Error code. You are advised to record it.
//            val rtnCode: Int =
//                intent.getIntExtra(UpdateKey.FAIL_CODE, DeltaRecord.DEFAULT_VALUE.toInt())
            // Failure information. You are advised to record it.
            val rtnMessage = intent.getStringExtra(UpdateKey.FAIL_REASON)
            val info = intent.getSerializableExtra(UpdateKey.INFO)
            // Check whether the app has an update by checking whether info obtained is of the ApkUpgradeInfo type.
            if (info is ApkUpgradeInfo) {
                // Call the showUpdateDialog API to display the update pop-up. The demo has an independent button for displaying the pop-up. Therefore, this API is not called here. For details, please refer to the checkUpdatePop() method.
                client.showUpdateDialog(apiActivity, info, false)
            }
        }

        override fun onMarketInstallInfo(p0: Intent?) {
//            TODO("Not yet implemented")
        }

        override fun onMarketStoreError(p0: Int) {
//            TODO("Not yet implemented")
        }

        override fun onUpdateStoreError(p0: Int) {
//            TODO("Not yet implemented")
        }
    }
}
