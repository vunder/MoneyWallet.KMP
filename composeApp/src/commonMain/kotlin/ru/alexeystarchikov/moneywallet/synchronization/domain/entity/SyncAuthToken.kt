package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

data class SyncAuthToken(
    val userId: String,
    val header: String
) {
    companion object {
        val EMPTY = SyncAuthToken("", "")
    }
}