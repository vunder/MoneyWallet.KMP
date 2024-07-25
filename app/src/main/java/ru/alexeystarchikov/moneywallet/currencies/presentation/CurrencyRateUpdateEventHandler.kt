package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrencyRateUpdateEventHandler(eventState: State<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current

    LaunchedEffect(Unit) {
        snapshotFlow { eventState.value }
            .collect { rateUpdateEvent ->
                Log.d("", "eventState=${rateUpdateEvent}")

                when (rateUpdateEvent) {
                    is RateUpdateEvent.GettingValue -> {
                        snackbarHostState.showSnackbar(
                            message = localContext.getString(R.string.currency_refreshing_rate),
                            duration = SnackbarDuration.Indefinite
                        )
                    }

                    is RateUpdateEvent.Error -> {
                        snackbarHostState.showSnackbar(
                            "Error while getting currency rate\n${rateUpdateEvent.message}"
                        )
                    }

                    is RateUpdateEvent.NotFound -> {
                        snackbarHostState.showSnackbar(
                            "Rate for ${rateUpdateEvent.isoCode} not found"
                        )
                    }

                    else -> {
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                }
            }
    }
}