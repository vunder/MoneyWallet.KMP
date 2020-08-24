package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.android.parcel.Parcelize

@Parcelize
@Entity(
        tableName = "Project",
        indices = [Index(name = "ProjectIndex", value = ["ParentProjectProjectID"])]
)
data class Project(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "ProjectID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = "",

        @ColumnInfo(name = "FullName")
        var fullName: String? = null,

        @ColumnInfo(name = "Description")
        var description: String? = null,

        @ColumnInfo(name = "ParentProjectProjectID")
        var parentId: Int? = null
) : SyncModel(), Parcelable {

    @Ignore
    constructor(name: String) : this(name, null) {
    }

    @Ignore
    constructor(name: String, parent: Project?) : this() {
        this.name = name
        parentId = parent?.id
        if (parent == null) {
            fullName = name
        } else {
            fullName = parent.fullName + ":" + name
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (super.equals(other)) return true
        return id == (other as? Project)?.id
    }

    override fun hashCode(): Int = super.hashCode()
}