package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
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
