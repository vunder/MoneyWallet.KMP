package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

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
