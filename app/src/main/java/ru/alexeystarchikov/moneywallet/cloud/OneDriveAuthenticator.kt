package ru.alexeystarchikov.moneywallet.cloud

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

interface OneDriveAuthenticator {
    val state: StateFlow<AuthState>
    val currentState: AuthState
    val authHeader: String

    /**
     * Returns true when already signed-in
     */
    fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean
    fun initialize(context: Context): Boolean

    fun signOut(): Flow<Boolean>
}
