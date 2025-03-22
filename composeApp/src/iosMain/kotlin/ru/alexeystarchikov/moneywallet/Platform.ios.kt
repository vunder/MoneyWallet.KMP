package ru.alexeystarchikov.moneywallet

import platform.Foundation.NSDateFormatter
import platform.UIKit.UIDevice

class IOSPlatform: Platform {
    override val name: String =
        UIDevice.currentDevice.systemName + " " + UIDevice.currentDevice.systemVersion
    override val deviceName: String = UIDevice.currentDevice.model
    override val platform: String = "ios"
    override fun getMonthNames(): List<String> {
        return NSDateFormatter().monthSymbols.map { it.toString() }
    }
}

actual fun getPlatform(): Platform = IOSPlatform()