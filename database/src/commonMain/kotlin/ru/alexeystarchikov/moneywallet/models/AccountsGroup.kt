package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "AccountsGroup",
    indices = [
        Index(name = "AccountsGroupIdIndex", value = ["AccountsGroupID"])
    ]
)
data class AccountsGroup(
    @PrimaryKey
    @ColumnInfo(name = "AccountsGroupID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel()
