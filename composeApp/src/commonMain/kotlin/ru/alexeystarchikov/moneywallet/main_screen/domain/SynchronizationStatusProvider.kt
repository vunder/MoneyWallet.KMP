package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.flow.Flow

interface SynchronizationStatusProvider {
    val syncInProgress: Flow<Boolean>

    val isRunning: Boolean
    fun launchOnce(authUserId: String, authHeader: String)
}