package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.loan_calculator_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanCalculatorScreen(
    viewModel: LoanCalculatorViewModel,
    onGoBack: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(), // for iOS
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(Res.string.loan_calculator_title)) },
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
        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
        val deviceConfiguration = DeviceConfiguration.fromWindowSizeClass(windowSizeClass)
        if (
            deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT
            || deviceConfiguration == DeviceConfiguration.TABLET_PORTRAIT
        ) {
            Column(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                OptionsSection(
                    modifier = Modifier
                        .fillMaxWidth(),
                    viewModel = viewModel,
                    formatAmount = { it.format(2) },
                    formatPercent = { currentPlatform.formatNumber(it, 2) }
                )

                ChartSection(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 8.dp),
                    viewModel = viewModel
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                OptionsSection(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                    viewModel = viewModel,
                    formatAmount = { it.format(2) },
                    formatPercent = { currentPlatform.formatNumber(it, 2) }
                )

                ChartSection(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(2f),
                    viewModel = viewModel
                )
            }
        }
    }
}
