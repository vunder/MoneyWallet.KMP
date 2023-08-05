package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.SyncModel
import java.util.UUID

data class ProjectWithLevel(
    @ColumnInfo(name = "ProjectID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "ParentProjectProjectID")
    var parentId: UUID? = null,

    @ColumnInfo(name = "Level")
    var level: Int = -1
) : SyncModel()
