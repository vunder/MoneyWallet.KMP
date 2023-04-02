package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import android.content.IntentSender
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.requestUpdateFlow
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

class ApplicationUpdateChecker : AppUpdateCheck {
    override suspend fun checkForUpdate(activity: Activity) {
        val appUpdateManager = AppUpdateManagerFactory.create(activity)

        // Returns an intent object that you use to check for an update.
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                // This example applies an immediate update. To apply a flexible update
                // instead, pass in AppUpdateType.FLEXIBLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                // Request the update.
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        // Pass the intent that is returned by 'getAppUpdateInfo()'.
                        appUpdateInfo,
                        // Or 'AppUpdateType.FLEXIBLE' for flexible updates.
                        AppUpdateType.IMMEDIATE,
                        // The current activity making the update request.
                        activity,
                        // Include a request code to later monitor this update request.
                        MY_REQUEST_CODE
                    )
                }
                catch (exception: Throwable) {
                    val updateInfoProps = mutableMapOf(
                        "appUpdateInfo.availableVersionCode" to appUpdateInfo.availableVersionCode().toString(),
                        "appUpdateInfo.bytesDownloaded" to appUpdateInfo.bytesDownloaded().toString(),
                        "appUpdateInfo.clientVersionStalenessDays" to (appUpdateInfo.clientVersionStalenessDays()?.toString() ?: ""),
                        "appUpdateInfo.installStatus" to appUpdateInfo.installStatus().toString(),
                        "appUpdateInfo.packageName" to appUpdateInfo.packageName(),
                        "appUpdateInfo.totalBytesToDownload" to appUpdateInfo.totalBytesToDownload().toString(),
                        "appUpdateInfo.updateAvailability" to appUpdateInfo.updateAvailability().toString(),
                        "appUpdateInfo.updatePriority" to appUpdateInfo.updatePriority().toString()
                    )
                    CrashesHelper.logError(exception, "Check for app update (Google)", updateInfoProps)
                }
            }
            if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                appUpdateManager.completeUpdate()
            }
        }

//        appUpdateManager.requestUpdateFlow()
//            .filterIsInstance<AppUpdateResult.Available>()
//            .collect {
//                if (!activity.isFinishing
//                    && it.updateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
//                ) {
//                    try {
//                        it.startImmediateUpdate(activity, MY_REQUEST_CODE)
//                    } catch (e: IntentSender.SendIntentException) {
////                                CrashesHelper.logError(e, "checkForUpdate.addOnSuccessListener");
//                    }
//                }
//            }
    }

    companion object {
        const val MY_REQUEST_CODE = 12345
    }
}
