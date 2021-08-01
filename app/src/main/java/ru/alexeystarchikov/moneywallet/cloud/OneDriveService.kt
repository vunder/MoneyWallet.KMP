package ru.alexeystarchikov.moneywallet.cloud

import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.cloud.models.Quota

interface OneDriveService {
    val isRegistered: Boolean
    suspend fun init(): Boolean
    suspend fun signOut(): Boolean
    suspend fun getSubscribers(): List<String>
    fun register(deviceName: String, registerListener: ((Boolean) -> Unit))
    fun unregister(deviceName: String?, unRegisterListener: ((Boolean) -> Unit))
    fun sendTransaction(subscriber: String, filename: String, content: ByteArray): Completable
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
