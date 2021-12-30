package ru.alexeystarchikov.moneywallet

import android.content.Context

import android.os.Build

class StoreCheck : AppStoreCheck {
    override fun checkCurrentStore(context: Context): Boolean {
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
