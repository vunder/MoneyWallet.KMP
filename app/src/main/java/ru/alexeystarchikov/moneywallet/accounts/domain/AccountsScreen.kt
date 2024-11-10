package ru.alexeystarchikov.moneywallet.accounts.domain

import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.asString

sealed class AccountsScreen(val route: String) {
    data object AccountEdit : AccountsScreen("account-edit") {
        fun edit(accountId: Uuid) = buildString {
            append(route)
            append('/')
            append(accountId.asString())
        }
    }

    data object AccountGroupEdit : AccountsScreen("account-group-edit") {
        fun edit(accountGroupId: Uuid) = buildString {
            append(route)
            append('/')
            append(accountGroupId.asString())
        }
    }

    data object AccountProjection : AccountsScreen("account-projection") {
        fun projection(accountId: Uuid) = buildString {
            append(route)
            append('/')
            append(accountId.asString())
        }
    }
}