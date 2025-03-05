package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthLayerWrapper {
    val state: Flow<AuthState>
    val currentState: AuthState
    val authHeader: String
    val userId: String

    /**
     * Returns true when already signed-in
     */
    suspend fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean
    suspend fun initialize(context: Context): Boolean

    fun signOut(): Flow<Boolean>
}
