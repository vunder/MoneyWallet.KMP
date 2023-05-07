//package ru.alexeystarchikov.moneywallet.helpers
//
//import android.app.Application
//import ru.alexeystarchikov.moneywallet.BuildConfig
//import ru.rustore.geo.MapGlobalConfig
//import ru.rustore.geo.MapViewConfig
//import ru.rustore.sdk.billingclient.RuStoreBillingClient
//import ru.rustore.sdk.billingclient.utils.resolveForBilling
//import ru.rustore.sdk.core.exception.RuStoreException
//
//object StoreHelper {
//    fun configure(app: Application) {
//        MapGlobalConfig.setMapGlobalConfig(
//            MapViewConfig(
//                apiKey = BuildConfig.MapsApiKey
//            )
//        )
//
//        try {
//            RuStoreBillingClient.init(
//                application = app,
//                consoleApplicationId = "278490047",
//                deeplinkScheme = "mwapp"
//            )
//        } catch (e: Throwable) {
//            CrashesHelper.logError(e, "RuStore StoreHelper.configure")
//            if (e is RuStoreException)
//                e.resolveForBilling(app)
//        }
//    }
//}
