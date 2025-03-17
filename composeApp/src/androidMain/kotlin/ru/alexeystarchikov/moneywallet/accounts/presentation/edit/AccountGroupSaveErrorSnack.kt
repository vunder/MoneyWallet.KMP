package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountGroupEditError

@Composable
fun AccountGroupSaveErrorSnack(errors: Flow<AccountGroupEditError>) {
    val localContext = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            when (it) {
                AccountGroupEditError.EmptyName ->
                    snackbarHostState.showSnackbar(localContext.getString(R.string.account_group_edit_name_empty_error))

                AccountGroupEditError.NoError -> snackbarHostState.currentSnackbarData?.dismiss()
            }
        }
    }
}