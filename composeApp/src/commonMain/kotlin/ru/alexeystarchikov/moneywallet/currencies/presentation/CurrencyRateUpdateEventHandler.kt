package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.currency_refreshing_rate
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrencyRateUpdateEventHandler(eventState: State<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        snapshotFlow { eventState.value }
            .collect { rateUpdateEvent ->
                Log.d("", "eventState=${rateUpdateEvent}")

                when (rateUpdateEvent) {
                    is RateUpdateEvent.GettingValue -> {
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.currency_refreshing_rate),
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