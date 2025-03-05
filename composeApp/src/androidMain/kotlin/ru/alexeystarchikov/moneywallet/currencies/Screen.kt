package ru.alexeystarchikov.moneywallet.currencies

import androidx.glance.action.ActionParameters

sealed class Screen(val route: String) {
    data object CurrenciesScreen : Screen("currencies-list")
    data object CurrencyEditScreen : Screen("currency")

    fun withArgs(vararg parameters: String) =
        buildString {
            append(route)
            parameters.forEach {
                append('/')
                append(it)
            }
        }
}
