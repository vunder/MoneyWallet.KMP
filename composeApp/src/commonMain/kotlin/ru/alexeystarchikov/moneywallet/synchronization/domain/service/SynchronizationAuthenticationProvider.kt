package ru.alexeystarchikov.moneywallet.synchronization.domain.service

interface SynchronizationAuthenticationProvider : AuthLayerWrapper {
    val syncProvider: SyncAuthProvider
}
