package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
        tableName = "AccountGroupPair",
        indices = [
            Index(name = "AccountGroupPairGroupIndex", value = ["ParentGroupAccountsGroupID"]),
            Index(name = "AccountGroupPairAccountIndex", value = ["AccountAccountID"])
        ]
)
data class AccountGroupPair(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "AccountGroupPairID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentGroupAccountsGroupID")
        var accountGroupId: Int = 0,

        @ColumnInfo(name = "AccountAccountID")
        var accountId: Int = 0
) : SyncModel() {
    constructor(groupId: Int, accountId: Int) : this(accountGroupId = groupId, accountId = accountId)
}