package ru.alexeystarchikov.moneywallet.currencies

sealed class Screen(val route: String) {
    data object CurrenciesScreen : Screen("currencies")
    data object CurrencyEditScreen : Screen("currency")
}
