package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import kotlinx.coroutines.flow.Flow

interface AuthLayerWrapper {
    val state: Flow<AuthState>
    val currentState: AuthState
    val authHeader: String
    val userId: String

    /**
     * Returns true when already signed-in
     */
    suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean
    suspend fun initialize(): Boolean

    fun signOut(): Flow<Boolean>
}
