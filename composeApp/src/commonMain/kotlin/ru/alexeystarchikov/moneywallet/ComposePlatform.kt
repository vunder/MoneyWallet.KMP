package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable

interface ComposePlatform {
    @Composable
    fun isPortrait(): Boolean
}

expect fun getComposePlatform(): ComposePlatform

private var composePlatform: ComposePlatform? = null

val currentComposePlatform: ComposePlatform
    get() {
        if (composePlatform == null)
            composePlatform = getComposePlatform()
        return composePlatform!!
    }