package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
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
import moneywallet.composeapp.generated.resources.projection
import moneywallet.composeapp.generated.resources.projection_months
import moneywallet.composeapp.generated.resources.projection_years
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.domain.Period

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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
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
                        Icon(Icons.Default.Settings, null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        val items by viewModel.projections.collectAsState(emptyList())
        LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPaddings)) {
            items.forEach { group ->
                stickyHeader {
                    ProjectionGroupItem(
                        modifier = Modifier.fillMaxWidth(),
                        title = group.first.monthTitle,
                        amount = group.first.amount,
                        balance = group.first.balance
                    )
                }
                items(group.second.size) {
                    val item = group.second[it]
                    Row {
                        Text("Item ${it + 1}")
                        Spacer(Modifier.size(8.dp))
                        Text(item.amount)
                        Spacer(Modifier.size(18.dp))
                        Text(item.date)
                    }
                }
            }
        }
    }
}