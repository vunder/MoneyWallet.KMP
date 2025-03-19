package ru.alexeystarchikov.moneywallet

import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.RELEASE} SDK ${Build.VERSION.SDK_INT}"
    override val deviceName: String = "${Build.MANUFACTURER}, ${Build.BRAND}, ${Build.MODEL}"
    override val platform: String = BuildKonfig.FLAVOR
}

actual fun getPlatform(): Platform = AndroidPlatform()