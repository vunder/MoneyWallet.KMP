package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Serializable
@Entity(
    tableName = "Receiver",
    indices = [
        Index(name = "ReceiverIdIndex", value = ["ReceiverID"])
    ]
)
data class Receiver(
    @Serializable(with = UUIDSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "ReceiverID")
    var id: UUID = emptyGuid(),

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
