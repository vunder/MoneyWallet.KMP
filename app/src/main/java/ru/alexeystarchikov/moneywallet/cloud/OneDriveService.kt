package ru.alexeystarchikov.moneywallet.cloud

import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.cloud.models.Quota

interface OneDriveService {
    val isRegistered: Boolean
    fun init(): Flow<Boolean>
    fun signOut(): Flow<Boolean>
    val subscribers: Observable<String>
    fun register(deviceName: String, registerListener: ((Boolean) -> Unit))
    fun unregister(deviceName: String?, unRegisterListener: ((Boolean) -> Unit))
    fun sendTransaction(subscriber: String, filename: String, content: ByteArray): Completable
    fun getTransactions(subscriber: String): Observable<ByteArray>
    fun getQuota(): Flow<Quota>
    val isNetworkEnabled: Boolean
    val isInitialized: Single<Boolean>
    fun sendBackup(content: ByteArray?, filename: String?): Observable<Int>
}
