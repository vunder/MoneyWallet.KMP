package ru.alexeystarchikov.moneywallet.synchronization.domain

import com.mimetis.dotmim.sync.set.SyncRow
import com.mimetis.dotmim.sync.serialization.Converter

class AuthUserIdConverter(private val userId: String) : Converter {
    override val key: String
        get() = "UserId"

    override fun beforeSerialize(row: SyncRow) {
        row["UserId"] = userId
    }

    override fun afterDeserialized(row: SyncRow) {
        row["UserId"] = null
    }
}
