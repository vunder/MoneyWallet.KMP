package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TransactionEditBackHandler(
    state: State<Boolean>,
    callback: () -> Unit
) {
    BackHandler(state.value) {
        if (state.value)
            callback()
    }
}