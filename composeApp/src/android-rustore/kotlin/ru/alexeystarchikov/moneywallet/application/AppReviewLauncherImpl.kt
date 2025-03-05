package ru.alexeystarchikov.moneywallet.application

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
import ru.rustore.sdk.review.RuStoreReviewManagerFactory

class AppReviewLauncherImpl(private val storage: AppRateStorage) : AppReviewLauncher {
    override fun launchReview(activity: Activity) {
        val manager = RuStoreReviewManagerFactory.create(activity)
        manager.requestReviewFlow()
            .addOnSuccessListener { result ->
                manager.launchReviewFlow(result)
                    .addOnCompletionListener { // Review flow has finished, continue your app flow.
                        CoroutineScope(Dispatchers.IO).launch {
                            storage.setAgreeShowDialog(false)
                        }
                    }
                    .addOnFailureListener { throwable ->
                        // Review flow has finished, continue your app flow.
                        CrashesHelper.logError(throwable, "RuStore.Review.launchReviewFlow")
                        CoroutineScope(Dispatchers.IO).launch {
                            storage.setRemindInterval()
                        }
                    }
            }
            .addOnFailureListener { throwable ->
                // There was some problem, continue regardless of the result.
                if (throwable !is RuStoreUserUnauthorizedException && throwable !is RuStoreNotInstalledException) {
                    CrashesHelper.logError(throwable, "RuStore.Review.requestReviewFlow")
                    CoroutineScope(Dispatchers.IO).launch {
                        storage.setRemindInterval()
                    }
                }
            }
    }
}