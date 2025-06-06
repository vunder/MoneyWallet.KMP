package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper

class AppGallerySubscriptionHelper : AndroidSubscriptionHelper {
    override fun setShowProgressHandler(handler: ((String) -> Unit)?) {
        TODO("Not yet implemented")
    }

    override fun setHideProgressHandler(handler: (() -> Unit)?) {
        TODO("Not yet implemented")
    }

    override fun setErrorHandler(handler: (() -> Unit)?) {
        TODO("Not yet implemented")
    }

    override fun launchBilling(onError: (String) -> Unit) {
        TODO("Not yet implemented")
    }

    override fun onActivityResult(requestCode: Int, data: Intent?) {
        TODO("Not yet implemented")
    }

    override fun onNewIntent(intent: Intent?) {
        TODO("Not yet implemented")
    }
}