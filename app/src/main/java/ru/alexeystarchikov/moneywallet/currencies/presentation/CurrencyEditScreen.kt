package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent

@Composable
fun CurrencyEditScreen(
    viewModel: CurrencyViewModel,
    onGoBack:() -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val currencies = viewModel.currencies.collectAsState()
    val currencyName = viewModel.currencyName.collectAsState()
    val isoCode = viewModel.isoCode.collectAsState()
    val suffix = viewModel.suffix.collectAsState()
    val prefixOrSuffix = viewModel.prefixOrSuffix.collectAsState()
    val digits = viewModel.digits.collectAsState()
    val rate = viewModel.rate.collectAsState()
    val rateUpdateStatus = viewModel.rateUpdateStatus.collectAsState()
    Log.d("CurrencyFragment", "rateUpdateStatus=${rateUpdateStatus.value}")

    when (rateUpdateStatus.value) {
        is RateUpdateEvent.GettingValue -> {
            val text = stringResource(id = R.string.currency_refreshing_rate)
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    message = text,
                    duration = SnackbarDuration.Indefinite
                )
            }
        }

        is RateUpdateEvent.Updated -> snackbarHostState.currentSnackbarData?.dismiss()
        is RateUpdateEvent.Error -> {
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    message = "Error while getting currency rate",
                    duration = SnackbarDuration.Long
                )
            }
        }

        is RateUpdateEvent.NotFound -> {
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    message = "Rate for ${isoCode.value} not found",
                    duration = SnackbarDuration.Long
                )
            }
        }

        else -> snackbarHostState.currentSnackbarData?.dismiss()
    }

    CurrencyScreen(
        modifier = Modifier.fillMaxSize(),
        snackbarHostState = snackbarHostState,
        currencies = currencies,
        name = currencyName,
        onNameChange = { viewModel.setCurrencyName(it) },
        isoCode = isoCode,
        onIsoCodeChange = { viewModel.setIsoCode(it) },
        suffix = suffix,
        onSuffixChange = { viewModel.setSuffix(it) },
        prefixOrSuffix = prefixOrSuffix,
        onPrefixOrSuffixChange = { viewModel.setPrefixOrSuffix(it) },
        digits = digits,
        onDigitsChange = { viewModel.setDigits(it) },
        rate = rate,
        onRateChange = { viewModel.setRate(it) },
        onRateRefresh = { viewModel.refreshRate() },
        onSave = {
            if (viewModel.trySaveCurrency())
                onGoBack()
        }
    )
}
