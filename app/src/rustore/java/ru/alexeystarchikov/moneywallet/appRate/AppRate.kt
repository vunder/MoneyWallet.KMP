package ru.alexeystarchikov.moneywallet.appRate

import android.app.Activity
import android.content.Context
import androidx.fragment.app.FragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.rustore.sdk.core.tasks.OnCompleteListener
import ru.vk.store.sdk.review.RuStoreReviewManagerFactory
import ru.vk.store.sdk.review.model.ReviewInfo

class AppRate(
    context: Context
) : AppRateBase(context) {
    override fun launchAppReview(activity: Activity) {
        val manager = RuStoreReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener(object : OnCompleteListener<ReviewInfo> {
            override fun onSuccess(result: ReviewInfo) {
                manager.launchReviewFlow(activity as FragmentActivity, result)
                    .addOnCompleteListener(object : OnCompleteListener<Unit> {
                        override fun onSuccess(result: Unit) {
                            // Review flow has finished, continue your app flow.
                            AppRatePreferenceHelper.setAgreeShowDialog(context, false)
                        }

                        override fun onFailure(throwable: Throwable) {
                            // Review flow has finished, continue your app flow.
                            CrashesHelper.logError(throwable, "RuStore.Review.launchReviewFlow")
                            AppRatePreferenceHelper.setRemindInterval(context)
                        }
                    })
            }

            override fun onFailure(throwable: Throwable) {
                // There was some problem, continue regardless of the result.
                CrashesHelper.logError(throwable, "RuStore.Review.requestReviewFlow")
                AppRatePreferenceHelper.setRemindInterval(context)
            }
        })
    }
}
