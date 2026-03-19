package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup

class AccountGroupDetails {
    @Embedded
    lateinit var accountsGroup: AccountsGroup

    @Relation(
        parentColumn = "AccountsGroupID",
        entityColumn = "AccountID",
        associateBy = Junction(
            AccountGroupPair::class,
            parentColumn = "ParentGroupAccountsGroupID",
            entityColumn = "AccountAccountID"
        )
    )
    lateinit var accounts: List<Account>

    @Relation(
        parentColumn = "AccountsGroupID",
        entityColumn = "ParentGroupAccountsGroupID",
    )
    lateinit var pairs: List<AccountGroupPair>
}
