package ru.alexeystarchikov.moneywallet.core.helpers

import android.content.Context
import android.os.Build

internal fun MutableMap<String, String>.fillDeviceProperties() {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.BuildConfig.FLAVOR

    this["Device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
    this["OSVersion"] =
        "Android ${Build.VERSION.CODENAME} ${Build.VERSION.RELEASE} ${Build.VERSION.SDK_INT}"
}

internal fun MutableMap<String, String>.fillOSProperties(context: Context) {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.BuildConfig.FLAVOR

    val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
    else
        context.packageManager.getInstallerPackageName(context.packageName)
    this["InstallerPackageName"] = source ?: ""
}
