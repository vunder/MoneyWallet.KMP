package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_settings_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportViewPhoneScreen(
    reportViewModel: ReportDetailsViewModel,
    onReportSettings: () -> Unit,
    onReportTransactions: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val title = reportViewModel.reportTitle.collectAsState()
                    Text(text = title.value, maxLines = 1)
                },
                navigationIcon = { BackNavigationButton(onClick = onGoBack) },
                actions = {
                    IconButton(onClick = onReportSettings) {
                        Icon(painterResource(Res.drawable.baseline_settings_24), null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        ReportViewScreen(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPaddings.calculateTopPadding()),
            viewModel = reportViewModel,
            onReportTransactionsClick = onReportTransactions
        )
    }
}
