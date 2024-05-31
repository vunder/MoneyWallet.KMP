package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed class TransactionEditScreen(val route: String) {
    data object EditorScreen : TransactionEditScreen("transaction-edit") {
        fun edit(transactionId: UUID) = buildString {
            append(route)
            append("?transactionId=")
            append(transactionId.asString())
        }

        fun duplicate(transactionId: UUID) = buildString {
            append(route)
            append("?transactionId=")
            append(transactionId.asString())
            append("&duplicate=true")
        }
    }

    data object AccountSelectScreen : TransactionEditScreen("account-select")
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

    data object ProjectSelectScreen : TransactionEditScreen("project-select")
    data object ReceiverSelectScreen : TransactionEditScreen("receiver-select")
    data object AddReceiverScreen : TransactionEditScreen("add-receiver")
    data object AmountScreen : TransactionEditScreen("transaction-amount")
}