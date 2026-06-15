package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup

class AccountGroupDetails {
    @Embedded
    lateinit var accountsGroup: AccountsGroup

    @Relation(
        parentColumns = ["AccountsGroupID"],
        entityColumns = ["AccountID"],
        associateBy = Junction(
            AccountGroupPair::class,
            parentColumns = ["ParentGroupAccountsGroupID"],
            entityColumns = ["AccountAccountID"]
        )
    )
    lateinit var accounts: List<Account>

    @Relation(
        parentColumns = ["AccountsGroupID"],
        entityColumns = ["ParentGroupAccountsGroupID"],
    )
    lateinit var pairs: List<AccountGroupPair>
}
