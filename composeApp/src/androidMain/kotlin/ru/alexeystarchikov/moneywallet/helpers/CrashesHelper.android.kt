package ru.alexeystarchikov.moneywallet.helpers

import android.os.Build
import ru.alexeystarchikov.moneywallet.getCurrentStore

actual object DeviceProperties {
    actual fun fill(properties: MutableMap<String, String>) {
        properties["StoreFlavor"] = getCurrentStore()
        properties["DeviceManufacturer"] = Build.MANUFACTURER
        properties["DeviceModel"] = Build.MODEL
        properties["DeviceBrand"] = Build.BRAND
        properties["DeviceProduct"] = Build.PRODUCT
        properties["OSVersion"] = Build.VERSION.RELEASE
        properties["SDKVersion"] = Build.VERSION.SDK_INT.toString()
    }
}
