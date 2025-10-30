package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_edit_name_empty_error
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountGroupEditError

@Composable
fun AccountGroupSaveErrorSnack(errors: Flow<AccountGroupEditError>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            when (it) {
                AccountGroupEditError.EmptyName ->
                    snackbarHostState.showSnackbar(getString(Res.string.account_group_edit_name_empty_error))

                AccountGroupEditError.NoError -> snackbarHostState.currentSnackbarData?.dismiss()
            }
        }
    }
}