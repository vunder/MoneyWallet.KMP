package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent

class BillingHelper(
    private val activity: Activity
) {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun checkPurchase() {
        TODO("not implemented")
    }

    fun purchaseProVersion() {
        TODO("not implemented")
    }

    fun onActivityResult(requestCode: Int, data: Intent?) {
    }
}
