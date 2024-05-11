package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel

@Composable
fun AccountGroupEditBackHandler(
    viewModel: AccountGroupEditViewModel,
    callback: () -> Unit
) {
    BackHandler(viewModel.changed) {
        if (viewModel.changed)
            callback()
    }
}
