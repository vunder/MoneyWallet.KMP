package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDetailsScreen(
    viewModel: BudgetDetailsViewModel,
    onEdit: () -> Unit,
    onTransactionClick: (UUID) -> Unit,
    onGoBack: () -> Unit
) {
    val info = viewModel.budgetInfo.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::prevPeriod) {
                            Icon(Icons.Default.ChevronLeft, null)
                        }
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(
                                R.string.budget_details_title,
                                info.value.name.replace("\"", "\\\"")
                            ),
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        IconButton(onClick = viewModel::nextPeriod) {
                            Icon(Icons.Default.ChevronRight, null)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, "")
            }
        }
    ) { innerPaddings ->
        val statistics by viewModel.statistics.collectAsState(initial = persistentListOf())
        val periodsInfo by viewModel.infoWithPeriods.collectAsState()
        val transactions = viewModel.transactions.collectAsLazyPagingItems()

        BudgetDetailsContent(
            modifier = Modifier.padding(innerPaddings),
            info = info,
            statistics = statistics,
            periodsInfo = periodsInfo,
            transactions = transactions,
            onTransactionClick = onTransactionClick
        )
    }
}
