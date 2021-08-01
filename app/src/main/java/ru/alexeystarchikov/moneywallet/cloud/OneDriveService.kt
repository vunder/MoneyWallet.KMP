package ru.alexeystarchikov.moneywallet.cloud

import io.reactivex.rxjava3.core.Observable
import ru.alexeystarchikov.moneywallet.cloud.models.Quota

interface OneDriveService {
    val isRegistered: Boolean
    suspend fun init(): Boolean
    suspend fun signOut(): Boolean
    suspend fun getSubscribers(): List<String>
    suspend fun register(deviceName: String): Boolean
    suspend fun unregister(deviceName: String): Boolean
    suspend fun sendTransaction(subscriber: String, filename: String, content: ByteArray)
    fun getTransactions(subscriber: String): Observable<ByteArray>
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
