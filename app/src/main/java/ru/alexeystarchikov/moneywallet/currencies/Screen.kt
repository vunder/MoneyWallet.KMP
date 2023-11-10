package ru.alexeystarchikov.moneywallet.currencies

sealed class Screen(val route: String) {
    data object CurrenciesScreen : Screen("currencies")
    data object CurrencyEditScreen : Screen("currency/{currencyId}")

    fun withArgs(vararg parameters: String): String {
        return buildString {
            append(route)
            parameters.forEach { append('/').append(it) }
        }
    }
}
