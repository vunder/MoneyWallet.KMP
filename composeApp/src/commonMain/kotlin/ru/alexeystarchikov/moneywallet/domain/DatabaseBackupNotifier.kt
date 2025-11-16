package ru.alexeystarchikov.moneywallet.domain

interface DatabaseBackupNotifier {
    suspend fun init()
    suspend fun update(title: String, text: String, p: Any)
    suspend fun progress(title: String, text: String, progress: Int, max: Int, p: Any)
    fun genericError(title: String, text: String, subText: String)
    suspend fun quotaError(title: String, text: String)
    suspend fun signinError(title: String, text: String)
    fun finish(title: String, text: String, subText: String)
    fun cancel()
}
