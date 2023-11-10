package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import java.util.UUID

@Composable
fun CurrencyEditScreen(
    currencyId: UUID,
    navController: NavHostController
) {
    val viewModel = hiltViewModel<CurrencyViewModel>()
    viewModel.setCurrencyId(currencyId)

    val snackbarHostState = remember { SnackbarHostState() }

    val currencies by viewModel.currencies.collectAsState()
    val currencyName by viewModel.currencyName.collectAsState()
    val isoCode by viewModel.isoCode.collectAsState()
    val suffix by viewModel.suffix.collectAsState()
    val prefixOrSuffix by viewModel.prefixOrSuffix.collectAsState()
    val digits by viewModel.digits.collectAsState()
    val rate by viewModel.rate.collectAsState()
    val rateUpdateStatus by viewModel.rateUpdateStatus.collectAsState()
    Log.d("CurrencyFragment", "rateUpdateStatus=$rateUpdateStatus")

    when (rateUpdateStatus) {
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
                    message = "Rate for $isoCode not found",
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
                navController.popBackStack()
        }
    )
}
