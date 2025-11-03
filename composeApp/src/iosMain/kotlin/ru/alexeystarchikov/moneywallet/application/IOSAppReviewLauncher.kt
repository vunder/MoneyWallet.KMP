package ru.alexeystarchikov.moneywallet.application

import platform.StoreKit.SKStoreReviewController
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher

class IOSAppReviewLauncher : AppReviewLauncher {
    override fun launchReview() {
        SKStoreReviewController.requestReview()
    }
}
