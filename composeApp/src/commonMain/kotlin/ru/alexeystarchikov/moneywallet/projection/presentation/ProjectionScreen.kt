package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_settings_24
import moneywallet.composeapp.generated.resources.projection
import moneywallet.composeapp.generated.resources.projection_months
import moneywallet.composeapp.generated.resources.projection_years
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionSummaryModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectionScreen(
    viewModel: ProjectionViewModel,
    onGoBack: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(), // for iOS
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(Res.string.projection)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(
                            painterResource(Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    var expanded by remember { mutableStateOf(false) }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        val rangePeriod by viewModel.period.collectAsState(Period.Months(0))
                        val factor = remember(rangePeriod.count) {
                            when (rangePeriod) {
                                is Period.Months -> rangePeriod.count - 1f
                                is Period.Years -> rangePeriod.count + 10f
                            }
                        }
                        val title = stringResource(
                            when (rangePeriod) {
                                is Period.Months -> Res.string.projection_months
                                is Period.Years -> Res.string.projection_years
                            },
                            rangePeriod.count
                        )
                        ProjectionSlider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            value = factor,
                            title = title,
                            onFactorChange = viewModel::setFactor
                        )
                    }
                    IconButton(
                        onClick = { expanded = true }
                    ) {
                        Icon(painterResource(Res.drawable.baseline_settings_24), null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        val state by viewModel.uiState.collectAsState(ProjectionSummaryModel.EMPTY to emptyList())
        val summary = state.first
        val projection = state.second
        LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPaddings)) {
            if (summary != ProjectionSummaryModel.EMPTY) {
                item {
                    ProjectionSummary(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        projectedTotal = summary.total,
                        projectedBalance = summary.balance
                    )
                }
            }
            projection.forEach { pair ->
                val group = pair.first
                val items = pair.second
                stickyHeader {
                    ProjectionGroupItem(
                        modifier = Modifier
                            .fillMaxWidth(),
                        title = group.monthTitle,
                        amount = group.amount,
                        balance = group.balance
                    )
                }
                items(items.size) {
                    val item = items[it]
                    ProjectionItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = {})
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        date = item.date,
                        year = item.year,
                        source = item.source.text(),
                        dest = item.dest.text(),
                        receiver = item.receiver,
                        project = item.project,
                        memo = item.memo,
                        amount = item.amount,
                        account = item.account,
                        balance = item.balance
                    )
                }
            }
            if (summary != ProjectionSummaryModel.EMPTY) {
                item {
                    ProjectionSummary(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        projectedTotal = summary.total,
                        projectedBalance = summary.balance
                    )
                }
            }
        }
    }
}
