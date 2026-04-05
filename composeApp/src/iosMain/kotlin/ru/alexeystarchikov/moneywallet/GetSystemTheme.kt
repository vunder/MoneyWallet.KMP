package ru.alexeystarchikov.moneywallet

import platform.UIKit.UITraitCollection
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.currentTraitCollection

actual fun getSystemTheme(): String {
    return when (UITraitCollection.currentTraitCollection.userInterfaceStyle) {
        UIUserInterfaceStyle.UIUserInterfaceStyleDark -> "dark"
        UIUserInterfaceStyle.UIUserInterfaceStyleLight -> "light"
        UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified -> "unspecified"
        else -> "unknown"
    }
}
