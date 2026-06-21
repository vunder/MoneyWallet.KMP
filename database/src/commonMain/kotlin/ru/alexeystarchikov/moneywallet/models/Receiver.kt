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

    //    public String getFullName() {
    //        return mFullName;
    //    }
    //    public void setFullName(String fullName) {
    //        mFullName = fullName;
    //    }
    //    @ColumnInfo(name = "FullName")
    //    private String mFullName;
    @ColumnInfo(name = "Description")
    var description: String? = null
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(id = emptyGuid(), name = name)

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (super.equals(other)) return true
        return id == (other as? Receiver)?.id
    }

    override fun hashCode(): Int = super.hashCode()
}
