package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import moneywallet.currencies.generated.resources.Res
import moneywallet.currencies.generated.resources.currency_refreshing_rates
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrenciesRateUpdateEventHandler(errors: Flow<RateUpdateEvent>) {
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(Unit) {
        errors.collect {
            Log.d("", "CurrenciesRateUpdateEventHandler eventState=${it}")
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                is RateUpdateEvent.GettingValue -> {
                    CoroutineScope(Dispatchers.Default).launch {
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.currency_refreshing_rates),
                            duration = SnackbarDuration.Indefinite
                        )
                    }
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
