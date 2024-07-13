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
fun CurrencyRateUpdateEventHandler(eventState: State<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current

    when (val rateUpdateEvent = eventState.value) {
        is RateUpdateEvent.GettingValue -> LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(
                message = localContext.getString(R.string.currency_refreshing_rate),
                duration = SnackbarDuration.Indefinite
            )
        }

        is RateUpdateEvent.Error -> LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(
                "Error while getting currency rate\n${rateUpdateEvent.message}"
            )
        }

        is RateUpdateEvent.NotFound -> LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(
                "Rate for ${rateUpdateEvent.isoCode} not found"
            )
        }

//        is RateUpdateEvent.Updated -> LaunchedEffect(Unit) {
//            viewModel.resetDashboard()
//        }

        else -> snackbarHostState.currentSnackbarData?.dismiss()
    }

}