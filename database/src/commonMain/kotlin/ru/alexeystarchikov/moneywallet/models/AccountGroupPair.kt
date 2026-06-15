package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "AccountGroupPair",
    indices = [
        Index(name = "AccountGroupPairGroupIndex", value = ["ParentGroupAccountsGroupID"]),
        Index(name = "AccountGroupPairAccountIndex", value = ["AccountAccountID"]),
        Index(name = "AccountGroupPairIdIndex", value = ["AccountGroupPairID"])
    ]
)
data class AccountGroupPair(
    @PrimaryKey
    @ColumnInfo(name = "AccountGroupPairID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentGroupAccountsGroupID")
    var accountGroupId: Uuid,// = 0,

    @ColumnInfo(name = "AccountAccountID")
    var accountId: Uuid,// = 0

    @ColumnInfo(name = "Order", defaultValue = "0")
    var order: Int = 0
) : SyncModel() {
    constructor(groupId: Uuid, accountId: Uuid, order: Int) : this(
        accountGroupId = groupId,
        accountId = accountId,
        order = order
    )
}
