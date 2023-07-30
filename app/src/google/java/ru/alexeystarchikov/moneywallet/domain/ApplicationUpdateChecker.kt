package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import com.google.android.material.snackbar.Snackbar
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.UpdateAvailability
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

class ApplicationUpdateChecker : AppUpdateCheck {
    override suspend fun checkForUpdate(activity: Activity) {
        val appUpdateManager = AppUpdateManagerFactory.create(activity)

        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if ((appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                        || appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS)
                // This example applies an immediate update. To apply a flexible update
                // instead, pass in AppUpdateType.FLEXIBLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                // Request the update.
                appUpdateManager.startUpdateFlow(
                    // Pass the intent that is returned by 'getAppUpdateInfo()'.
                    appUpdateInfo,
                    activity,
                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                ).addOnSuccessListener {
                }.addOnFailureListener {
                    val updateInfoProps = mutableMapOf(
                        "appUpdateInfo.availableVersionCode" to appUpdateInfo.availableVersionCode()
                            .toString(),
                        "appUpdateInfo.bytesDownloaded" to appUpdateInfo.bytesDownloaded()
                            .toString(),
                        "appUpdateInfo.clientVersionStalenessDays" to (appUpdateInfo.clientVersionStalenessDays()
                            ?.toString() ?: ""),
                        "appUpdateInfo.installStatus" to appUpdateInfo.installStatus().toString(),
                        "appUpdateInfo.packageName" to appUpdateInfo.packageName(),
                        "appUpdateInfo.totalBytesToDownload" to appUpdateInfo.totalBytesToDownload()
                            .toString(),
                        "appUpdateInfo.updateAvailability" to appUpdateInfo.updateAvailability()
                            .toString(),
                        "appUpdateInfo.updatePriority" to appUpdateInfo.updatePriority().toString()
                    )
                    CrashesHelper.logError(it, "Start app update (Google)", updateInfoProps)
                }
            }
        }.addOnFailureListener {
            if (it is InstallException
                && (it.errorCode == InstallErrorCode.ERROR_APP_NOT_OWNED || it.errorCode == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND)
            ) {
                Snackbar.make(
                    activity.findViewById(android.R.id.content),
                    "Application was not installed not from the Google Play store\nIt may affect some features",
                    Snackbar.LENGTH_SHORT
                ).show()
            } else if (it.message != "Failed to bind to the service." && (it as? InstallException)?.errorCode != InstallErrorCode.ERROR_INSTALL_NOT_ALLOWED
            /** -6 **/
            )
                CrashesHelper.logError(it, "Check for app update (Google)")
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

    companion object {
        const val MY_REQUEST_CODE = 12345
    }
}
