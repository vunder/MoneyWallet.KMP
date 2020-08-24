package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "AccountsGroup")
data class AccountsGroup(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "AccountsGroupID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = ""
) : SyncModel()