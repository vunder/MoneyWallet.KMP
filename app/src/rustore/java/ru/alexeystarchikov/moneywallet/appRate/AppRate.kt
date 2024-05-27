package ru.alexeystarchikov.moneywallet.appRate

import android.app.Activity
import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
import ru.rustore.sdk.review.RuStoreReviewManagerFactory

class AppRate(
    context: Context
) : AppRateBase(context) {
    override fun launchAppReview(activity: Activity) {
        val manager = RuStoreReviewManagerFactory.create(activity)
        manager.requestReviewFlow()
            .addOnSuccessListener { result ->
                manager.launchReviewFlow(result)
                    .addOnCompletionListener { // Review flow has finished, continue your app flow.
                        AppRatePreferenceHelper.setAgreeShowDialog(context, false)
                    }
                    .addOnFailureListener { throwable ->
                        // Review flow has finished, continue your app flow.
                        CrashesHelper.logError(throwable, "RuStore.Review.launchReviewFlow")
                        AppRatePreferenceHelper.setRemindInterval(context)
                    }
            }
            .addOnFailureListener { throwable ->
                // There was some problem, continue regardless of the result.
                if (throwable !is RuStoreUserUnauthorizedException && throwable !is RuStoreNotInstalledException) {
                    CrashesHelper.logError(throwable, "RuStore.Review.requestReviewFlow")
                    AppRatePreferenceHelper.setRemindInterval(context)
                }
            }
    }
}
