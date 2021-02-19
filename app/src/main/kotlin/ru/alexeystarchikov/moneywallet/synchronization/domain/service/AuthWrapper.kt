package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

interface AuthWrapper {
    val state: StateFlow<AuthState>
    val token: String

    fun initialize(activity: Activity, canUseInteractiveFlow: Boolean)

    fun signOut()
}
