package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.currency_create_title
import moneywallet.composeapp.generated.resources.currency_edit_title
import moneywallet.composeapp.generated.resources.currency_refreshing_rate
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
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

    LaunchedEffect(Unit) {
        viewModel.rateUpdateStatus.collect {
            Log.d("CurrencyFragment", "rateUpdateStatus=${it}")
            snackbarHostState.currentSnackbarData?.dismiss()
            when (it) {
                is RateUpdateEvent.GettingValue -> {
                    CoroutineScope(Dispatchers.Default).launch {
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.currency_refreshing_rate),
                            duration = SnackbarDuration.Indefinite
                        )
                    }
                }

                is RateUpdateEvent.Updated -> snackbarHostState.currentSnackbarData?.dismiss()
                is RateUpdateEvent.Error -> {
                    snackbarHostState.showSnackbar(
                        message = "Error while getting currency rate",
                        duration = SnackbarDuration.Long
                    )
                }

                is RateUpdateEvent.NotFound -> {
                    snackbarHostState.showSnackbar(
                        message = "Rate for ${isoCode.value} not found",
                        duration = SnackbarDuration.Long
                    )
                }

                else -> {}
            }
        }
    }

    Scaffold(
        modifier = Modifier.imePadding() // for iOS
            .fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        stringResource(
                            if (viewModel.isNew)
                                Res.string.currency_create_title
                            else
                                Res.string.currency_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(
                            painterResource(Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { innerPaddings ->
        CurrencyScreen(
            modifier = Modifier
                .padding(innerPaddings)
                .consumeWindowInsets(innerPaddings)
                .fillMaxSize(),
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
            onSave = { viewModel.saveCurrency(onGoBack) }
        )
    }
}
