package ru.alexeystarchikov.moneywallet.synchronization

data class SynchronizationOptions(
    val userId: String = "",
    val authHeader: String = "",
    val syncType: Int,
    val jobType: String,
    val hideEmptyNotifications: Boolean = false,
    val forceHideNotifications: Boolean = false,
    val wifiOnly: Boolean
) {
    companion object {
        fun once(
            userId: String,
            authHeader: String,
            wifiOnly: Boolean
        ) = SynchronizationOptions(
            userId = userId,
            authHeader = authHeader,
            syncType = SYNC_NORMAL,
            jobType = MANUAL_SYNC,
            wifiOnly = wifiOnly
        )

        val SYNC_UNKNOWN = 0
        val SYNC_NORMAL = 1
        val SYNC_REPLACE_DATA_FROM_SERVER = 2

        val AUTO_SYNC = "auto"
        val MANUAL_SYNC = "manual"
        val SCHEDUAL_SYNC = "periodic"
    }
}