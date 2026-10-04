package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TransactionEditBackHandler(
    state: State<Boolean>,
    callback: () -> Unit
) {
    val navState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navState,
        isBackEnabled = state.value,
        onBackCompleted = {
            if (state.value)
                callback()
        }
    )
}
