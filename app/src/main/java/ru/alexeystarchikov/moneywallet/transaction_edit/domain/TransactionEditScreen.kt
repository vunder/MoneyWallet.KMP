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
    data object CategoryTransactionSelectScreen : TransactionEditScreen("category-select-transaction")
    data object AddCategoryScreen : TransactionEditScreen("add-category")
    data object CategorySplitSelectScreen : TransactionEditScreen("category-select-split")
    data object ProjectSelectScreen : TransactionEditScreen("project-select")
    data object ProjectSplitSelectScreen : TransactionEditScreen("project-select-split")
    data object AddProjectScreen : TransactionEditScreen("add-project")
    data object ReceiverSelectScreen : TransactionEditScreen("receiver-select")
    data object AddReceiverScreen : TransactionEditScreen("add-receiver")
    data object AmountScreen : TransactionEditScreen("transaction-amount")
    data object AmountSplitScreen : TransactionEditScreen("split-amount")
    data object SplitEditScreen : TransactionEditScreen("split-edit")
}