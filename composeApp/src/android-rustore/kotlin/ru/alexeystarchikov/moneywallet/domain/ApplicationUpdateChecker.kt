package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.rustore.sdk.appupdate.manager.factory.RuStoreAppUpdateManagerFactory
import ru.rustore.sdk.appupdate.model.AppUpdateOptions
import ru.rustore.sdk.appupdate.model.AppUpdateType
import ru.rustore.sdk.appupdate.model.InstallStatus
import ru.rustore.sdk.appupdate.model.UpdateAvailability
import ru.rustore.sdk.core.exception.RuStoreConnectionTimeout
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreOutdatedException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException

class ApplicationUpdateChecker : AppUpdateCheck {
    override suspend fun checkForUpdate(activity: Activity) {
        val updateManager = RuStoreAppUpdateManagerFactory.create(activity)
        updateManager
            .getAppUpdateInfo()
            .addOnSuccessListener { info ->
                if (info.updateAvailability == UpdateAvailability.UPDATE_AVAILABLE) {
                    when (info.installStatus) {
                        InstallStatus.PENDING -> {
                            updateManager.registerListener { state ->
                                if (state.installStatus == InstallStatus.DOWNLOADED) {
                                    updateManager
                                        .completeUpdate(AppUpdateOptions.Builder().appUpdateType(AppUpdateType.IMMEDIATE).build())
                                        .addOnFailureListener { throwable ->
                                            CrashesHelper.logError(throwable, "RuStore.completeUpdate(PENDING)")
                                        }
                                }
                            }
                            updateManager
                                .startUpdateFlow(
                                    info,
                                    AppUpdateOptions.Builder().appUpdateType(AppUpdateType.IMMEDIATE).build()
                                )
                                .addOnSuccessListener { resultCode ->

                                }
                                .addOnFailureListener { throwable ->
                                    CrashesHelper.logError(
                                        throwable,
                                        "RuStore.startUpdateFlow(PENDING)"
                                    )
                                }
                        }

                        InstallStatus.DOWNLOADED -> {
                            updateManager
                                .completeUpdate(AppUpdateOptions.Builder().appUpdateType(AppUpdateType.IMMEDIATE).build())
                                .addOnFailureListener { throwable ->
                                    if (throwable !is RuStoreConnectionTimeout)
                                        CrashesHelper.logError(
                                            throwable,
                                            "RuStore.completeUpdate(DOWNLOADED)"
                                        )
                                }
                        }
                    }
                }
            }
            .addOnFailureListener { throwable ->
                if (throwable.message?.contains("Unable to resolve host") != true
                    && throwable !is RuStoreConnectionTimeout
                    && throwable !is RuStoreNotInstalledException
                    && throwable !is RuStoreUserUnauthorizedException
                    && throwable !is RuStoreOutdatedException
                )
                    CrashesHelper.logError(throwable, "RuStore.getAppUpdateInfo")
            }
    }
}
