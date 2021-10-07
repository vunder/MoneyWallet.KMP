package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "AccountsGroup",
    indices = [
        Index(name = "AccountsGroupIdIndex", value = ["AccountsGroupID"])
    ]
)
data class AccountsGroup(
    @PrimaryKey
    @ColumnInfo(name = "AccountsGroupID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel()
