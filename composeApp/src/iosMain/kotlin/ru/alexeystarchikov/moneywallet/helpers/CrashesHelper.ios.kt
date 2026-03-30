package ru.alexeystarchikov.moneywallet.helpers

import platform.UIKit.UIDevice

actual object DeviceProperties {
    actual fun fill(properties: MutableMap<String, String>) {
        properties["StoreFlavor"] = "apple-store"
        properties["DeviceName"] = UIDevice.currentDevice.name
        properties["DeviceDescription"] = UIDevice.currentDevice.description ?: ""
        properties["DeviceModel"] = UIDevice.currentDevice.model
        properties["DeviceLocalizedModel"] = UIDevice.currentDevice.localizedModel
        properties["DeviceSystemName"] = UIDevice.currentDevice.systemName
        properties["DeviceSystemVersion"] = UIDevice.currentDevice.systemVersion
    }
}
