package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError

@Composable
fun BudgetSaveErrorSnack(value: State<BudgetEditError>) {
    val localContext = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current

    when (value.value) {
        BudgetEditError.EmptyName ->
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar(localContext.getString(R.string.budget_name_empty))
            }

        BudgetEditError.NoCategories ->
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar(localContext.getString(R.string.budget_categories_empty_message))
            }

        BudgetEditError.NoError -> snackbarHostState.currentSnackbarData?.dismiss()
    }
}