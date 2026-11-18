package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.currencies.currenciesNavKeys
import ru.alexeystarchikov.moneywallet.loanCalculator.loanCalculatorNavKeys
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.AuthRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.RootRoutes
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.projection.projectionNavKeys
import ru.alexeystarchikov.moneywallet.reports.reportsNavKeys
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes

@OptIn(ExperimentalSerializationApi::class)
private val composeAppNavKeys = SerializersModule {
    polymorphic(NavKey::class) {
        subclassesOfSealed(AccountRoutes.serializer())
        subclassesOfSealed(AccountDetailsRoutes.serializer())
        subclassesOfSealed(AuthRoutes.serializer())
        subclassesOfSealed(BudgetRoutes.serializer())
        subclassesOfSealed(MainRoutes.serializer())
        subclassesOfSealed(RootRoutes.serializer())
        subclassesOfSealed(PrefsRoutes.serializer())
        subclassesOfSealed(TransactionEditRoutes.serializer())
        subclassesOfSealed(TransactionsRoutes.serializer())
    }
}

/**
 * Saves and restores the navigation back stack on every platform. Non-Android targets have no
 * reflection, so every [NavKey] must be registered here (each module contributes its own routes).
 */
val navSavedStateConfig = SavedStateConfiguration {
    serializersModule = composeAppNavKeys +
            reportsNavKeys +
            currenciesNavKeys +
            loanCalculatorNavKeys +
            projectionNavKeys
}
