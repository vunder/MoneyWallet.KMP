package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface AppUpdateCheck {
    /** Whether the store's update dialog is open over the app; always false if the store doesn't report it. */
    val updateDialogOpen: StateFlow<Boolean>
        get() = NeverOpen

    suspend fun checkForUpdate(activity: Activity)

    private companion object {
        val NeverOpen = MutableStateFlow(false).asStateFlow()
    }
}
