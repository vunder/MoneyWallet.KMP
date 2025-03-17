package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError

@Composable
fun BudgetSaveErrorSnack(errors: Flow<BudgetEditError>) {
    val localContext = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                BudgetEditError.EmptyName ->
                    snackbarHostState.showSnackbar(localContext.getString(R.string.budget_name_empty))

                BudgetEditError.NoCategories ->
                    snackbarHostState.showSnackbar(localContext.getString(R.string.budget_categories_empty_message))

                BudgetEditError.NoError -> {}
            }
        }
    }
}