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
                Uri.parse("market://com.huawei.appmarket.applink?appId=101970299")
            )
        activity.startActivity(browserIntent)
    }
}
