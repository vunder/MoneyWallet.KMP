package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AccountGroupEditBackHandler(
    state: State<Boolean>,
    callback: () -> Unit
) {
    BackHandler(state.value) {
        if (state.value)
            callback()
    }
}
