package ru.alexeystarchikov.moneywallet.core.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import com.huawei.hms.api.HuaweiApiAvailability

const val EMUI_API = "ro.build.hw_emui_api_level"
const val UNKNOWN_API_LEVEL = -1

@SuppressLint("PrivateApi")
internal fun MutableMap<String, String>.fillDeviceProperties() {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.core.BuildConfig.FLAVOR

    this["Device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
    this["OSVersion"] =
        "Android ${Build.VERSION.CODENAME} ${Build.VERSION.RELEASE} ${Build.VERSION.SDK_INT}"

    val clazz = Class.forName("android.os.SystemProperties")
    val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
    val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int
    this["EmuiApiLevel"] = currentApiLevel.toString()
}

@SuppressLint("PrivateApi")
internal fun MutableMap<String, String>.fillOSProperties(context: Context) {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.core.BuildConfig.FLAVOR

    val clazz = Class.forName("android.os.SystemProperties")
    val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
    val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int
    this["EmuiApiLevel"] = currentApiLevel.toString()

    val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
    else
        context.packageManager.getInstallerPackageName(context.packageName)
    this["InstallerPackageName"] = source ?: ""

    this["isHuaweiMobileServicesAvailable"] =
            HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(context).toString()
}
