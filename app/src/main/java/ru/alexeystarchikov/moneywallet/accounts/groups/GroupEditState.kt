package ru.alexeystarchikov.moneywallet.accounts.groups

import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency

data class GroupEditState(
    val name: String,
    val isNameEmpty: Boolean,
    val accounts: List<AccountWithCurrency>
)
