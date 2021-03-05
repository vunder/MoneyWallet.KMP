package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface MSALWrapper {
    val state: StateFlow<AuthState>
    val authHeader: String

    /**
     * Returns true when already signed-in
     */
    fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean

    fun signOut(): Flow<Boolean>
}
