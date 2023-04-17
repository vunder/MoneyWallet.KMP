package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity

class ApplicationUpdateChecker : AppUpdateCheck {
    override suspend fun checkForUpdate(activity: Activity) {
        val updateManager = RuStoreAppUpdateManagerFactory.create(context)
        var appUpdateInfo: AppUpdateInfo? = null
        updateManager
            .getAppUpdateInfo()
            .addOnSuccessListener { info ->
                appUpdateInfo = info

                updateManager.registerListener { state ->
                    if (state.installStatus == InstallStatus.DOWNLOADED) {
                        updateManager
                            .completeUpdate()
                            .addOnFailureListener { throwable ->

                            }
                    }
                }
                updateManager
                    .startUpdateFlow(appUpdateInfo, AppUpdateOptions.Builder().build())
                    .addOnSuccessListener { resultCode ->

                    }
                    .addOnFailureListener { throwable ->

                    }
            }
            .addOnFailureListener { throwable ->

            }
    }
}
