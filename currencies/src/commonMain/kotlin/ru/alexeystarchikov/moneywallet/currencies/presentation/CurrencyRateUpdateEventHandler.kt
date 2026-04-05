package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import moneywallet.currencies.generated.resources.Res
import moneywallet.currencies.generated.resources.currency_refreshing_rate
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrencyRateUpdateEventHandler(events: Flow<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        events
            .collect { rateUpdateEvent ->
                Log.d("", "CurrencyRateUpdateEventHandler eventState=${rateUpdateEvent}")
                snackbarHostState.currentSnackbarData?.dismiss()

                when (rateUpdateEvent) {
                    is RateUpdateEvent.GettingValue -> {
                        CoroutineScope(Dispatchers.Default).launch {
                            snackbarHostState.showSnackbar(
                                message = getString(Res.string.currency_refreshing_rate),
                                duration = SnackbarDuration.Indefinite
                            )
                        }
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

                    else -> {}
                }
            }
    }
}
