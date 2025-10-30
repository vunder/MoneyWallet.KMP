package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CurrencyTransferUiState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState

@Composable
fun RefreshCurrencyRateState(state: State<CurrencyTransferUiState>) {
    val snackBarHostState = LocalSnackbarHostState.current
    when (val value = state.value.refreshRateState) {
        is RefreshRateState.Error -> LaunchedEffect(Unit) {
            snackBarHostState.showSnackbar(value.error)
        }

        is RefreshRateState.NoRate -> LaunchedEffect(Unit) {
            snackBarHostState.showSnackbar(value.message)
        }

        else -> {}
    }
}