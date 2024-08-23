package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Serializable
@Entity(
    tableName = "Category",
    indices = [
        Index(name = "CategoryIndex", value = ["ParentCategoryCategoryID"]),
        Index(name = "CategoryIdIndex", value = ["CategoryID"])
    ]
)
data class Category(
    @Serializable(with = UUIDSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "CategoryID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "IsIncome")
    var isIncome: Boolean = false,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @Serializable(with = UUIDSerializer::class)
    @ColumnInfo(name = "ParentCategoryCategoryID")
    var parentId: UUID? = null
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
