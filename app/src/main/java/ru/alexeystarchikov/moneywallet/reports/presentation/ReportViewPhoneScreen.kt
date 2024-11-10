package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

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
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = onReportSettings) {
                        Icon(Icons.Default.Settings, null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        ReportViewScreen(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            viewModel = reportViewModel,
            onReportTransactionsClick = onReportTransactions
        )
    }
}