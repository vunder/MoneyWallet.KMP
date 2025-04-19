package ru.alexeystarchikov.moneywallet.main_screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PinBackHandler() {
    val activity = LocalActivity.current
    BackHandler {
        activity?.finish()
    }
}