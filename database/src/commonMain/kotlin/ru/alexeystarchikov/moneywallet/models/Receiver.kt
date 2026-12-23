package ru.alexeystarchikov.moneywallet.models

import androidx.compose.runtime.Stable
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Serializable
@Entity(
    tableName = "Receiver",
    indices = [
        Index(name = "ReceiverIndex", value = ["ParentReceiverReceiverID"]),
        Index(name = "ReceiverIdIndex", value = ["ReceiverID"])
    ]
)
@Stable
data class Receiver(
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "ReceiverID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "ParentReceiverReceiverID")
    var parentId: Uuid? = null
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(name, null)

    @Ignore
    constructor(name: String, parent: Receiver?) : this(emptyGuid(), name, parent)

    @Ignore
    constructor(id: Uuid, name: String, parent: Receiver?, description: String? = null) : this() {
        this.id = id
        this.name = name
        this.description = description
        moveTo(parent)
    }

    /** Sets the parent and the matching [fullName]; descendants have to be updated separately */
    fun moveTo(parent: Receiver?) {
        parentId = parent?.id
        fullName = if (parent == null) name else (parent.fullName ?: parent.name) + ":" + name
    }

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (super.equals(other)) return true
        return id == (other as? Receiver)?.id
    }

    override fun hashCode(): Int = super.hashCode()
}
