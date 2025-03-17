package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError

@Composable
fun AccountSaveErrorSnack(errors: Flow<AccountEditError>) {
    val localContext = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            Log.d("", "AccountSaveErrorSnack with $it")
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                AccountEditError.EmptyName ->
                    snackbarHostState.showSnackbar(localContext.getString(R.string.account_edit_name_empty_error))

                AccountEditError.NoError -> {}
            }
            Log.d("", "AccountSaveErrorSnack finish")
        }
    }
}