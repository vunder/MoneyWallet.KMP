package ru.alexeystarchikov.moneywallet.application

import android.app.Activity
import android.content.Intent
import android.net.Uri
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher

class AppReviewLauncherImpl(storage: AppRateStorage): AppReviewLauncher {
    override fun launchReview(activity: Activity) {
        val browserIntent =
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("amzn://apps/android?p=ru.alexeystarchikov.moneywallet")
            )
        activity.startActivity(browserIntent)
    }
}