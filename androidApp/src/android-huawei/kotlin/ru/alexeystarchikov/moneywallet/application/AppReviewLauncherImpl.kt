package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.Intent
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import androidx.core.net.toUri

class AppReviewLauncherImpl(private val context: Context) : AppReviewLauncher {
    override fun launchReview() {
        val browserIntent =
            Intent(
                Intent.ACTION_VIEW,
                "market://com.huawei.appmarket.applink?appId=101970299".toUri()
            )
        context.startActivity(browserIntent)
    }
}