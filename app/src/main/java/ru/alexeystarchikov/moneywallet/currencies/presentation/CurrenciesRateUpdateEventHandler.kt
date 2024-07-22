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
fun CurrenciesRateUpdateEventHandler(eventState: State<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current

    LaunchedEffect(Unit) {
        snapshotFlow { eventState.value }
            .collect { currenciesUpdateEvent ->
                Log.d("", "currenciesUpdateEvent=${currenciesUpdateEvent}")

                when (currenciesUpdateEvent) {
                    is RateUpdateEvent.GettingValue -> {
                        snackbarHostState.showSnackbar(
                            message = localContext.getString(R.string.currency_refreshing_rates),
                            duration = SnackbarDuration.Indefinite
                        )
                    }

                    is RateUpdateEvent.Error -> {
                        snackbarHostState.showSnackbar(
                            "Error while updating currencies rates\n${currenciesUpdateEvent.message}"
                        )
                    }

//        is RateUpdateEvent.Updated -> LaunchedEffect(Unit) {
//            if (currenciesUpdateEvent.updatedCount > 0)
//                viewModel.resetDashboard()
//            if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite)
//                snackbarHostState.currentSnackbarData?.dismiss()
//        }

                    else -> snackbarHostState.currentSnackbarData?.dismiss()
                }
            }
    }
}