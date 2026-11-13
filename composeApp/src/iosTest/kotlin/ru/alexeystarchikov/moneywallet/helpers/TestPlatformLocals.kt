package ru.alexeystarchikov.moneywallet.helpers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIViewController

@Composable
actual fun ProvideTestPlatformLocals(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalUIViewController provides remember { UIViewController() }, content = content)
}
