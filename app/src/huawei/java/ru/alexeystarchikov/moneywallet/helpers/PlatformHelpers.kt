package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import com.google.android.gms.common.GoogleApiAvailability
import com.huawei.hms.api.HuaweiApiAvailability

const val EMUI_API = "ro.build.hw_emui_api_level"
const val UNKNOWN_API_LEVEL = -1

@SuppressLint("PrivateApi")
internal fun MutableMap<String, String>.fillDeviceProperties() {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.BuildConfig.FLAVOR

    this["Device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
    this["OSVersion"] =
        "Android ${Build.VERSION.CODENAME} ${Build.VERSION.RELEASE} ${Build.VERSION.SDK_INT}"

    val clazz = Class.forName("android.os.SystemProperties")
    val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
    val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int
    this["EmuiApiLevel"] = currentApiLevel.toString()

    this["GOOGLE_PLAY_SERVICES_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE
    this["GOOGLE_PLAY_STORE_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE
    this["GOOGLE_PLAY_SERVICES_VERSION_CODE"] =
        GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString()
}

@SuppressLint("PrivateApi")
internal fun MutableMap<String, String>.fillOSProperties(context: Context) {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.BuildConfig.FLAVOR

    val clazz = Class.forName("android.os.SystemProperties")
    val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
    val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int
    this["EmuiApiLevel"] = currentApiLevel.toString()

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
    this["isHuaweiMobileServicesAvailable"] =
        HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(context).toString()
}
