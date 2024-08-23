package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Serializable
@Entity(
    tableName = "Project",
    indices = [
        Index(name = "ProjectIndex", value = ["ParentProjectProjectID"]),
        Index(name = "ProjectIdIndex", value = ["ProjectID"])
    ]
)
data class Project(
    @Serializable(with = UUIDSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "ProjectID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @Serializable(with = UUIDSerializer::class)
    @ColumnInfo(name = "ParentProjectProjectID")
    var parentId: UUID? = null
) : SyncModel() {

    @Ignore
    constructor(name: String) : this(name, null)

    @Ignore
    constructor(name: String, parent: Project?) : this() {
        this.name = name
        parentId = parent?.id
        fullName = if (parent == null) {
            name
        } else {
            parent.fullName + ":" + name
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (super.equals(other)) return true
        return id == (other as? Project)?.id
    }

    override fun hashCode(): Int = super.hashCode()
}
