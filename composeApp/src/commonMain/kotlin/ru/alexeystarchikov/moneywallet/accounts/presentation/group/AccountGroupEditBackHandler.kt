package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import ru.alexeystarchikov.moneywallet.BackHandler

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
