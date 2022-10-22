package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import ru.rustore.sdk.billingclient.RuStoreBillingClient

object ActivityNewIntentHelper {
    fun onNewIntent(intent: Intent?) {
        RuStoreBillingClient.onNewIntent(intent)
    }
}
