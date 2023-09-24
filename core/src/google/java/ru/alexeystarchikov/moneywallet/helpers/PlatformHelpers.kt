package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.os.Build
import com.google.android.gms.common.GoogleApiAvailability

internal fun MutableMap<String, String>.fillDeviceProperties() {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.core.BuildConfig.FLAVOR

    this["Device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
    this["OSVersion"] =
        "Android ${Build.VERSION.CODENAME} ${Build.VERSION.RELEASE} ${Build.VERSION.SDK_INT}"
    this["GOOGLE_PLAY_SERVICES_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE
    this["GOOGLE_PLAY_STORE_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE
    this["GOOGLE_PLAY_SERVICES_VERSION_CODE"] =
        GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString()
}

internal fun MutableMap<String, String>.fillOSProperties(context: Context) {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.core.BuildConfig.FLAVOR

    val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
    else
        context.packageManager.getInstallerPackageName(context.packageName)
    this["InstallerPackageName"] = source ?: ""

    this["isGooglePlayServicesAvailable"] =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context).toString()
    this["getClientVersion"] =
        GoogleApiAvailability.getInstance().getClientVersion(context).toString()
    this["GOOGLE_PLAY_SERVICES_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE
    this["GOOGLE_PLAY_STORE_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE
    this["GOOGLE_PLAY_SERVICES_VERSION_CODE"] =
        GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString()
}
