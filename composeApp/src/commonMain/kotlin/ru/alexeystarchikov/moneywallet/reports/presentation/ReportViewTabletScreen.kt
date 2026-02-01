package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.paging.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.uuid.Uuid

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalComposeUiApi::class
)
@Composable
fun ReportViewTabletScreen(
    reportsViewModel: ReportsViewModel,
    reportViewModel: ReportDetailsViewModel,
    onTransactionClick: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
    val newReportDialogOpened = remember { mutableStateOf(false) }
    val navigator = rememberSupportingPaneScaffoldNavigator()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val title = reportViewModel.reportTitle.collectAsState()
                    Text(text = title.value, maxLines = 1)
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (navigator.canNavigateBack())
                            coroutineScope.launch {
                                navigator.navigateBack()
                            }
                        else
                            onGoBack()
                    }) {
                        Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                    }
                },
                actions = {
                    val configurationChangeCounter by reportViewModel.configurationChangeCounter.collectAsState()

                    ReportCreationMenu(
                        enabled = configurationChangeCounter > 0,
                        onNewReportClick = { newReportDialogOpened.value = true },
                        onSaveReportClick = { reportViewModel.saveCurrentConfiguration() }
                    )
                }
            )
        }
    ) { innerPaddings ->
        if (newReportDialogOpened.value) {
            val sourceTitle by reportViewModel.reportTitle.collectAsState()
            val sourceDescription by reportViewModel.reportDescription.collectAsState()
            val reportType by reportViewModel.reportType.collectAsState(ReportClassType.None)

            NewReportDialog(
                reportType = reportType,
                sourceName = sourceTitle,
                sourceDescription = sourceDescription,
                onDismissRequest = { newReportDialogOpened.value = false },
                onConfirm = {
                    newReportDialogOpened.value = false
                    reportsViewModel.addCustomReport(it)
                    reportViewModel.saveNewReport(it)
                }
            )
        }

        val navState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navState,
            isBackEnabled = navigator.canNavigateBack(),
            onBackCompleted = {
                coroutineScope.launch {
                    navigator.navigateBack()
                }
            }
        )

        SupportingPaneScaffold(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            directive = navigator.scaffoldDirective,
            value = navigator.scaffoldValue,
            mainPane = {
                AnimatedPane(modifier = Modifier.safeContentPadding()) {
                    ReportViewScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = reportViewModel,
                        onReportTransactionsClick = {
                            coroutineScope.launch {
                                navigator.navigateTo(SupportingPaneScaffoldRole.Extra)
                            }
                        }
                    )
                }
            },
            supportingPane = {
                AnimatedPane(modifier = Modifier.safeContentPadding()) {
                    val vm = koinViewModel<ReportSettingsViewModel>()

                    LaunchedEffect(Unit) {
                        reportViewModel.configuration.zip(reportViewModel.calculator) { config, calculator ->
                            Pair(config, calculator)
                        }.zip(reportViewModel.reportType) { pair, type ->
                            vm.setConfiguration(type, pair.first, pair.second)
                        }.collect {}
                    }

                    ReportSettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = vm
                    )
                }
            },
            extraPane = {
                AnimatedPane(modifier = Modifier.safeContentPadding()) {
                    val transactions = reportViewModel.transactions.collectAsLazyPagingItems()

                    ReportTransactionsScreen(
                        modifier = Modifier.fillMaxSize(),
                        transactions = transactions,
                        onClick = onTransactionClick
                    )
                }
            }
        )
    }
}
