package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import android.content.IntentSender
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.requestUpdateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

class ApplicationUpdateChecker : AppUpdateCheck {
    override suspend fun checkForUpdate(activity: Activity) {
        val appUpdateManager = AppUpdateManagerFactory.create(activity)
        appUpdateManager.requestUpdateFlow()
            .filter { it is AppUpdateResult.Available }
            .map { it as AppUpdateResult.Available }
            .catch {  }
            .collect {
                if (!activity.isFinishing && it.updateInfo.isUpdateTypeAllowed(
                        AppUpdateType.FLEXIBLE
                    )
                ) {
                    try {
                        it.startImmediateUpdate(activity, 1)
                    } catch (e: IntentSender.SendIntentException) {
//                                CrashesHelper.logError(e, "checkForUpdate.addOnSuccessListener");
                    }
                }
            }
    }
}
