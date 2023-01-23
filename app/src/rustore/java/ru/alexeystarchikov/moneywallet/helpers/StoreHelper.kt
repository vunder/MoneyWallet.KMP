package ru.alexeystarchikov.moneywallet.helpers

import android.app.Application
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException

object StoreHelper {
    fun configure(app: Application) {
        try {
            RuStoreBillingClient.init(
                application = app,
                consoleApplicationId = "278490047",
                deeplinkScheme = "mwapp"
            )
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "RuStore StoreHelper.configure")
            if (e is RuStoreException)
                e.resolveForBilling(app)
        }
    }
}
