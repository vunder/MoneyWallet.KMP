package ru.alexeystarchikov.moneywallet

import android.content.Context
import ru.rustore.sdk.billingclient.RuStoreBillingClient

class StoreCheck : AppStoreCheck {
    override fun checkCurrentStore(context: Context): Boolean {
//        RuStoreBillingClient.init()
        return true
//        val isAmazonDevice = Build.MANUFACTURER.equals("amazon", ignoreCase = true)
//
//        val installerName =
//            context.packageManager.getInstallerPackageName(context.packageName)
//        val fromAmazonStore =
//            installerName != null && installerName.equals("com.amazon.venezia", ignoreCase = true)
//
//        return isAmazonDevice || fromAmazonStore
    }
}
