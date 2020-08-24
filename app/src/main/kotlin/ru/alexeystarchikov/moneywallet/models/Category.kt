package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.android.parcel.Parcelize

@Parcelize
@Entity(
        tableName = "Category",
        indices = [Index(name = "CategoryIndex", value = ["ParentCategoryCategoryID"])]
)
data class Category(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "CategoryID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = "",

        @ColumnInfo(name = "IsIncome")
        var isIncome: Boolean = false,

        @ColumnInfo(name = "Description")
        var description: String? = null,

        @ColumnInfo(name = "FullName")
        var fullName: String? = null,

        @ColumnInfo(name = "ParentCategoryCategoryID")
        var parentId: Int? = null
) : SyncModel(), Parcelable {
    @Ignore
    constructor(name: String, income: Boolean, parent: Category?) : this() {
        this.name = name
        isIncome = income
        parentId = parent?.id
        fullName = if (parent == null) name else parent.fullName + ":" + name
    }

    @Ignore
    constructor(name: String, income: Boolean) : this(name, income, null)

    @Ignore
    constructor(name: String) : this(name, false, null)

    @Ignore
    constructor(name: String, parent: Category?) : this(name, false, parent)

    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        return id == (other as? Category)?.id
    }

    override fun hashCode(): Int = super.hashCode()
}