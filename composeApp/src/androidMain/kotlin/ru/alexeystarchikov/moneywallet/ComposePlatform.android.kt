package ru.alexeystarchikov.moneywallet

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

class AndroidComposePlatform : ComposePlatform {
    @Composable
    override fun isPortrait(): Boolean {
        val configuration = LocalConfiguration.current
        return configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    }
}

actual fun getComposePlatform(): ComposePlatform = AndroidComposePlatform()