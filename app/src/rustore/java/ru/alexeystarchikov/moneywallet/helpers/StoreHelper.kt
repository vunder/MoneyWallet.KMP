package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException

object StoreHelper {
    fun configure(applicationContext: Context) {
        try {
            RuStoreBillingClient.init(
                appContext = applicationContext,
                applicationId = BuildConfig.APPLICATION_ID,
                consoleApplicationId = "278490047",
                deeplinkPrefix = "mwapp://iamback"
            )
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "RuStore StoreHelper.configure")
            if (e is RuStoreException)
                e.resolveForBilling(applicationContext)
        }
    }
}
