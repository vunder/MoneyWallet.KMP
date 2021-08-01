package ru.alexeystarchikov.moneywallet.cloud

import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.cloud.models.Quota

interface OneDriveService {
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

    /**
     * Send database backup file
     *
     * @param content  Bytes to end
     * @param filename Desired filename
     * @return Upload progress 0-100
     */
    fun sendBackup(content: ByteArray?, filename: String?): Observable<Int>
}
