package ru.alexeystarchikov.moneywallet.dotmim.sync

object SyncVersion {
    const val current: String = "0.7.0"
    fun ensureVersion(v: String): String =
            if (v == "1") "0.5.7" else v
}
