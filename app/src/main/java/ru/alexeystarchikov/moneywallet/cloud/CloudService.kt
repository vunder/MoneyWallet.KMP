package ru.alexeystarchikov.moneywallet.cloud

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Quota

interface CloudService {
    val isRegistered: Boolean
    suspend fun init(): Boolean
    suspend fun signOut(): Boolean
    suspend fun getSubscribers(): List<String>
    suspend fun register(deviceName: String): Boolean
    suspend fun unregister(deviceName: String): Boolean
    suspend fun sendTransaction(subscriber: String, filename: String, content: String)
    fun getTransactions(subscriber: String): Flow<ByteArray>
    suspend fun getQuota(): Quota
    val isNetworkEnabled: Boolean
}
