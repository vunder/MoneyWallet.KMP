package ru.alexeystarchikov.moneywallet.accounts.domain

sealed class AccountGroupScreen(val route: String) {
    data object GroupEdit : AccountGroupScreen("account-group-edit")
    data object AddAccount : AccountGroupScreen("account-group-edit-add-account")
    data object DeleteAccount : AccountGroupScreen("account-group-edit-delete-account")
}
