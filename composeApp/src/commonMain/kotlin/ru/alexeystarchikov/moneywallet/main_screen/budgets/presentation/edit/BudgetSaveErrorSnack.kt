package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_categories_empty_message
import moneywallet.composeapp.generated.resources.budget_name_empty
import moneywallet.composeapp.generated.resources.budget_period_invalid
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError

@Composable
fun BudgetSaveErrorSnack(errors: Flow<BudgetEditError>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                BudgetEditError.EmptyName ->
                    snackbarHostState.showSnackbar(getString(Res.string.budget_name_empty))

                BudgetEditError.NoCategories ->
                    snackbarHostState.showSnackbar(getString(Res.string.budget_categories_empty_message))

                BudgetEditError.InvalidPeriod ->
                    snackbarHostState.showSnackbar(getString(Res.string.budget_period_invalid))

                BudgetEditError.NoError -> {}
            }
        }
    }
}