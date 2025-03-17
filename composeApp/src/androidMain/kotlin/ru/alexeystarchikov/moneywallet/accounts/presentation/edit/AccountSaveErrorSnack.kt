package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError

@Composable
fun AccountSaveErrorSnack(value: State<AccountEditError>) {
    val localContext = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current

    when (value.value) {
        AccountEditError.EmptyName ->
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar(localContext.getString(R.string.account_edit_name_empty_error))
            }

        AccountEditError.NoError -> snackbarHostState.currentSnackbarData?.dismiss()
    }
}