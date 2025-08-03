package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

class IOSComposePlatform : ComposePlatform {
    @Composable
    override fun isPortrait(): Boolean {
        val configuration = LocalWindowInfo.current
        return configuration.containerSize.height > configuration.containerSize.width
    }
}

actual fun getComposePlatform(): ComposePlatform = IOSComposePlatform()