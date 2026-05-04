package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher

class AppReviewLauncherImpl(
    private val storage: AppRateStorage,
    private val context: Context,
    private val crashLogger: CrashLogger
) : AppReviewLauncher {
    override fun launchReview() {
        val activity = (context as AndroidApp).activity ?: return
        val manager = ReviewManagerFactory.create(activity)
        val reviewRequest = manager.requestReviewFlow()
        reviewRequest.addOnCompleteListener { request ->
            if (request.isSuccessful) {
                // We got the ReviewInfo object
                val reviewInfo = request.result
                val flow = manager.launchReviewFlow(activity, reviewInfo)
                flow.addOnSuccessListener {
                    CoroutineScope(Dispatchers.IO).launch {
                        storage.setAgreeShowDialog(false)
                    }
                }
                flow.addOnFailureListener {
                    //Error while review, postponing review to later
                    crashLogger.logError(it, "Google.Review.launchReviewFlow")
                    CoroutineScope(Dispatchers.IO).launch {
                        storage.setRemindInterval()
                    }
                }
            } else {
                // There was some problem, continue regardless of the result.
                CoroutineScope(Dispatchers.IO).launch {
                    storage.setRemindInterval()
                }
            }
        }
    }
}