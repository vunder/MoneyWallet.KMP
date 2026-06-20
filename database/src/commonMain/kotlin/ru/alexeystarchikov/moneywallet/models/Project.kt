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
    tableName = "Project",
    indices = [
        Index(name = "ProjectIndex", value = ["ParentProjectProjectID"]),
        Index(name = "ProjectIdIndex", value = ["ProjectID"])
    ]
)
@Stable
data class Project(
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "ProjectID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "ParentProjectProjectID")
    var parentId: Uuid? = null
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
