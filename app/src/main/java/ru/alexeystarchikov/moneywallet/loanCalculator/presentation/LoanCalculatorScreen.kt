package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanCalculatorScreen(
    viewModel: LoanCalculatorViewModel,
    onGoBack: () -> Unit
) {
    val formatter = remember {
        (NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat).apply {
            applyPattern("#,###.##")
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = R.string.loan_calculator_title)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT)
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
                    formatValue = { formatter.format(it) }
                )

                ChartSection(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    viewModel = viewModel
                )
            }
        else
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
                    formatValue = { formatter.format(it) }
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