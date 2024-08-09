package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ReportViewTabletScreen(
    reportViewModel: CustomReportViewModel,
    defaultMode: Int = -1,
    onReportTransactions: () -> Unit,
    onGoBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val title = reportViewModel.reportTitle().collectAsState()
                    Text(text = title.value, maxLines = 1)
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
//                actions = {
//                    IconButton(onClick = onReportSettings) {
//                        Icon(Icons.Default.Settings, null)
//                    }
//                }
            )
        }
    ) { innerPaddings ->
        val navigator = rememberSupportingPaneScaffoldNavigator()

        BackHandler(navigator.canNavigateBack()) {
            navigator.navigateBack()
        }

        SupportingPaneScaffold(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            directive = navigator.scaffoldDirective,
            value = navigator.scaffoldValue,
            mainPane = {
                ReportViewScreen(
                    modifier = Modifier.fillMaxSize(),
                    viewModel = reportViewModel,
                    defaultMode = defaultMode,
                    onReportTransactionsClick = onReportTransactions
                )
            },
            supportingPane = {
                LaunchedEffect(Unit) {
                    reportViewModel.configurationChangeCounter.collect {
                        reportViewModel.refreshIfChanged()
                    }
                }

                ReportSettingsScreen(
                    modifier = Modifier.fillMaxSize(),
                    viewModel = reportViewModel
                )
            }
        )
    }
}