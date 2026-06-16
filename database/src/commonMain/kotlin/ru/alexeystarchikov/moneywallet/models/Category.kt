package ru.alexeystarchikov.moneywallet.models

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
    tableName = "Category",
    indices = [
        Index(name = "CategoryIndex", value = ["ParentCategoryCategoryID"]),
        Index(name = "CategoryIdIndex", value = ["CategoryID"])
    ]
)
data class Category(
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "CategoryID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "IsIncome")
    var isIncome: Boolean = false,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "ParentCategoryCategoryID")
    var parentId: Uuid? = null
) : SyncModel() {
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
