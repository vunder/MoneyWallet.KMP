package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "AccountsGroup",
    indices = [
        Index(name = "AccountsGroupIdIndex", value = ["AccountsGroupID"])
    ]
)
data class AccountsGroup(
    @ColumnInfo(name = "AccountsGroupID")
    var id: Int = 0,

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel()
