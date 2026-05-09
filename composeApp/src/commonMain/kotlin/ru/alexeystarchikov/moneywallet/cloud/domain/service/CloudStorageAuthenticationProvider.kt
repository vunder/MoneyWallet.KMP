package ru.alexeystarchikov.moneywallet.cloud.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

interface CloudStorageAuthenticationProvider : AuthLayerWrapper {
    val storageProvider: CloudStorageAuthProvider
}
