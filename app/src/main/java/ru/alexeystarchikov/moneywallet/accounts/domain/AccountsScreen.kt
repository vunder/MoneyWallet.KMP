package ru.alexeystarchikov.moneywallet.accounts.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import java.util.UUID

sealed class AccountsScreen(val route: String) {
    data object AccountsAndGroupsList : AccountsScreen("account-and-account-group-list")

    data object AccountEdit : AccountsScreen("account-edit") {
        fun edit(accountId: UUID) = buildString {
            append(route)
            append('/')
            append(accountId.asString())
        }
    }

    data object AccountGroupEdit : AccountsScreen("account-group-edit") {
        fun edit(accountGroupId: UUID) = buildString {
            append(route)
            append('/')
            append(accountGroupId.asString())
        }
    }

    data object AccountProjection : AccountsScreen("account-projection") {
        fun projection(accountId: UUID) = buildString {
            append(route)
            append('/')
            append(accountId.asString())
        }
    }
}