package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Serializable
sealed interface BudgetRoutes : NavKey {
    @Serializable
    data object List : BudgetRoutes

    @Serializable
    data class Details(val budgetId: String) : BudgetRoutes

    @Serializable
    data class Edit(val budgetId: String) : BudgetRoutes {
        constructor() : this(emptyGuid().asString())
    }

    @Serializable
    data class Amount(val value: String, val precision: Int) : BudgetRoutes

    @Serializable
    data object Categories : BudgetRoutes

    @Serializable
    data object DateRange : BudgetRoutes

    @Serializable
    data object Projects : BudgetRoutes

    @Serializable
    data object Accounts : BudgetRoutes

    @Serializable
    data object Receivers : BudgetRoutes

    @Serializable
    data class Delete(val budgetId: String, val budgetName: String) : BudgetRoutes
}
