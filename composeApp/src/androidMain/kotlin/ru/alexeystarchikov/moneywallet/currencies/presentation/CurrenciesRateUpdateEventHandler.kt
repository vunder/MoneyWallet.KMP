package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrenciesRateUpdateEventHandler(errors: Flow<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current

    LaunchedEffect(Unit) {
        errors.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                is RateUpdateEvent.GettingValue -> {
                    snackbarHostState.showSnackbar(
                        message = localContext.getString(R.string.currency_refreshing_rates),
                        duration = SnackbarDuration.Indefinite
                    )
                }

                is RateUpdateEvent.Error -> {
                    snackbarHostState.showSnackbar(
                        "Error while updating currencies rates\n${it.message}"
                    )
                }

                is RateUpdateEvent.Updated ->
                    snackbarHostState.showSnackbar(
                        "Updated ${it.updatedCount} currencies"
                    )

                else -> {}
            }
        }
    }
}