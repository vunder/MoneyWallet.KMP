package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrenciesRateUpdateEventHandler(eventState: State<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current

    when (val currenciesUpdateEvent = eventState.value) {
        is RateUpdateEvent.GettingValue -> {
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    message = localContext.getString(R.string.currency_refreshing_rates),
                    duration = SnackbarDuration.Indefinite
                )
            }
        }

        is RateUpdateEvent.Error -> {
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    "Error while updating currencies rates\n${currenciesUpdateEvent.message}"
                )
            }
        }

        is RateUpdateEvent.Updated -> LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(
                "Updated ${currenciesUpdateEvent.updatedCount} currencies"
            )
        }

        else -> snackbarHostState.currentSnackbarData?.dismiss()
    }
}