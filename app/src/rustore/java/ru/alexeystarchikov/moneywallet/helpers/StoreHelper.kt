package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.rustore.sdk.billingclient.RuStoreBillingClient

object StoreHelper {
    fun configure(applicationContext: Context) {
        RuStoreBillingClient.init(
            appContext = applicationContext,
            applicationId = BuildConfig.APPLICATION_ID,
            consoleApplicationId = "278490047",
            deeplinkPrefix = "yourappscheme://iamback"
        )
    }
}
