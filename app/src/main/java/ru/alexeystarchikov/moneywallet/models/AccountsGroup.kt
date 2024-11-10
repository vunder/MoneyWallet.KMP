package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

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
