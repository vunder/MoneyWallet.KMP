package ru.alexeystarchikov.moneywallet.appRate

import android.app.Activity
import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory

class AppRate(
    context: Context
) : AppRateBase(context) {
    override fun launchAppReview(activity: Activity) {
        val manager = ReviewManagerFactory.create(activity)
        val reviewRequest = manager.requestReviewFlow()
        reviewRequest.addOnCompleteListener { request ->
            if (request.isSuccessful) {
                // We got the ReviewInfo object
                val reviewInfo = request.result
                reviewInfo.let {
                    val flow = manager.launchReviewFlow(activity, it)
                    flow.addOnSuccessListener {
                        AppRatePreferenceHelper.setAgreeShowDialog(context, false)
                    }
                    flow.addOnFailureListener {
                        //Error while review, postponing review to later
                        AppRatePreferenceHelper.setRemindInterval(context)
                    }
                }
            } else {
                // There was some problem, continue regardless of the result.
                AppRatePreferenceHelper.setRemindInterval(context)
            }
        }
    }
}
