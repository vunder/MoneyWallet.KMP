package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyEditScreen(
    viewModel: CurrencyViewModel,
    onGoBack: () -> Unit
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        stringResource(
                            id = if (viewModel.isNew)
                                R.string.currency_create_title
                            else
                                R.string.currency_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        CurrencyScreen(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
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
}
