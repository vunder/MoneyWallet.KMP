package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed class TransactionEditScreen(val route: String) {
    data object EditorScreen : TransactionEditScreen("transaction-edit")

    data object AccountSelectScreen : TransactionEditScreen("account-select") {
        fun select(accountId: UUID = emptyGuid()) = buildString {
            append(route)
            if (accountId.isNotEmpty())
                append("?accountId=${accountId.asString()}")
        }
    }

    data object CategorySelectScreen : TransactionEditScreen("category-select") {
        fun select(categoryId: UUID = emptyGuid(), showAccounts: Boolean = false) = buildString {
            append(route)
            append("?showAccounts=${showAccounts}")
            if (categoryId.isNotEmpty())
                append("&categoryId=${categoryId.asString()}")
        }

        fun account(accountId: UUID = emptyGuid()) = buildString {
            append(route)
            append("?showAccounts=true")
            if (accountId.isNotEmpty())
                append("&accountId=${accountId.asString()}")
        }
    }

    data object ProjectSelectScreen : TransactionEditScreen("project-select") {
        fun select(projectId: UUID = emptyGuid()) = buildString {
            append(route)
            if (projectId.isNotEmpty())
                append("?projectId=${projectId.asString()}")
        }
    }

    data object ReceiverSelectScreen : TransactionEditScreen("receiver-select") {
        fun select(receiverId: UUID = emptyGuid()) = buildString {
            append(route)
            if (receiverId.isNotEmpty())
                append("?receiverId=${receiverId.asString()}")
        }
    }

    data object AddReceiverScreen : TransactionEditScreen("add-receiver")
    data object AmountScreen : TransactionEditScreen("transaction-amount")
}