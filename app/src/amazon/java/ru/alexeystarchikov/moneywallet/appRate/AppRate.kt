package ru.alexeystarchikov.moneywallet.appRate

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri

class AppRate(
    context: Context
) : AppRateBase(context) {
    override fun launchAppReview(activity: Activity) {
        val browserIntent =
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("amzn://apps/android?p=ru.alexeystarchikov.moneywallet")
            )
        activity.startActivity(browserIntent)
    }
}
