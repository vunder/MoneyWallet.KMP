package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Parcelize
@Entity(
    tableName = "Project",
    indices = [
        Index(name = "ProjectIndex", value = ["ParentProjectProjectID"]),
        Index(name = "ProjectIdIndex", value = ["ProjectID"])
    ]
)
data class Project(
    @PrimaryKey
    @ColumnInfo(name = "ProjectID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "ParentProjectProjectID")
    var parentId: UUID? = null
) : SyncModel(), Parcelable {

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
