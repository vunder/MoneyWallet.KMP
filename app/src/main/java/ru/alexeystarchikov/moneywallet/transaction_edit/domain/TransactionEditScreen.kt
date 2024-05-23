package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed class TransactionEditScreen(val route: String) {
    data object AccountSelectScreen : TransactionEditScreen("account-select") {
        fun select(accountId: UUID = emptyGuid()) = buildString {
            append(route)
            if (accountId.isNotEmpty())
                append("?accountId=${accountId.asString()}")
        }
    }
}