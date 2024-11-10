package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.SyncModel

data class CategoryWithLevel(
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

    @ColumnInfo(name = "ParentCategoryCategoryID")
    var parentId: Uuid? = null,

    @ColumnInfo(name = "Level")
    var level: Int = -1
) : SyncModel()
