package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_edit_name_empty_error
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError

@Composable
fun AccountSaveErrorSnack(errors: Flow<AccountEditError>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            Log.d("", "AccountSaveErrorSnack with $it")
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                AccountEditError.EmptyName ->
                    snackbarHostState.showSnackbar(getString(Res.string.account_edit_name_empty_error))

                AccountEditError.NoError -> {}
            }
            Log.d("", "AccountSaveErrorSnack finish")
        }
    }
}