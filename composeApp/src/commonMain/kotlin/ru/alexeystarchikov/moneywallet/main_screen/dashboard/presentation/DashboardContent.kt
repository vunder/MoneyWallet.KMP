package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_chevron_right_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_play_arrow_24
import moneywallet.composeapp.generated.resources.baseline_skip_next_24
import moneywallet.composeapp.generated.resources.dashboard_all_count
import moneywallet.composeapp.generated.resources.dashboard_categories_other
import moneywallet.composeapp.generated.resources.dashboard_categories_total
import moneywallet.composeapp.generated.resources.dashboard_widget_categories
import moneywallet.composeapp.generated.resources.dashboard_widget_chart
import moneywallet.composeapp.generated.resources.dashboard_widget_placeholder
import moneywallet.composeapp.generated.resources.dashboard_widget_recent_operations
import moneywallet.composeapp.generated.resources.schedule_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_postpone
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_message
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import moneywallet.composeapp.generated.resources.schedule_skip
import moneywallet.composeapp.generated.resources.title_accounts
import moneywallet.composeapp.generated.resources.title_budgets
import moneywallet.composeapp.generated.resources.title_schedule
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.skipEndsSeries
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategoriesPieUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.WindowUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategorySliceUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountsUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardLayout
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardOperationUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    valuesState: State<DashboardValuesState>,
    format: (BigDecimal) -> String,
    schedules: ImmutableList<ScheduleUiModel>,
    budgets: ImmutableList<BudgetUiModel>,
    onDashboardTransactions: (ReviewType) -> Unit,
    period: DashboardPeriod = DashboardPeriod.Default,
    onPeriodChange: (DashboardPeriod) -> Unit = {},
    needAskScheduleExecution: () -> Boolean,
    executeSchedule: (Uuid) -> Unit,
    editAndExecuteSchedule: (Uuid) -> Unit,
    getNextPayDate: suspend (Uuid, Int) -> String,
    skipSchedule: (Uuid, Int) -> Unit,
    postponeSchedule: (Uuid, LocalDateTime) -> Unit,
    onScheduleClick: (Uuid) -> Unit,
    onBudgetClick: (Uuid) -> Unit,
    accounts: DashboardAccountsUiState = DashboardAccountsUiState.Empty,
    recentOperations: ImmutableList<DashboardOperationUiModel> = persistentListOf(),
    onOperationClick: (Uuid) -> Unit = {},
    categoriesPie: CategoriesPieUiState = CategoriesPieUiState.Empty,
    pace: PaceUiState? = null,
    window: WindowUiState? = null,
    chartMode: DashboardChartMode = DashboardChartMode.PACE,
    onChartModeChange: (DashboardChartMode) -> Unit = {},
    onAccountClick: (Uuid) -> Unit = {},
    onAllAccounts: () -> Unit = {}
) {
    var scheduleExecuteConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleExecuteConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleExecutionDialog(
            date = scheduleExecuteConfirmation.date.dateText,
            amount = scheduleExecuteConfirmation.amount.text,
            isLastOccurrence = scheduleExecuteConfirmation.isLastOccurrence,
            onConfirm = {
                executeSchedule(scheduleExecuteConfirmation.id)
                scheduleExecuteConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleExecuteConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var scheduleEditAndExecuteConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleEditAndExecuteConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleExecutionDialog(
            date = scheduleEditAndExecuteConfirmation.date.dateText,
            amount = scheduleEditAndExecuteConfirmation.amount.text,
            isLastOccurrence = true,
            onConfirm = {
                editAndExecuteSchedule(scheduleEditAndExecuteConfirmation.id)
                scheduleEditAndExecuteConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleEditAndExecuteConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var scheduleSkipConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleSkipConfirmation != ScheduleUiModel.EMPTY) {
        val counter = remember { mutableStateOf(1) }
        val nextDate = remember { mutableStateOf("") }
        LaunchedEffect(counter.value) {
            nextDate.value = getNextPayDate(scheduleSkipConfirmation.id, counter.value)
        }
        ScheduleSkipDialog(
            date = scheduleSkipConfirmation.date.dateText,
            amount = scheduleSkipConfirmation.amount.text,
            skipCount = counter,
            onIncSkip = { counter.value += 1 },
            onDecSkip = { counter.value = (counter.value - 1).coerceAtLeast(1) },
            nextDate = nextDate,
            endsSeries = skipEndsSeries(scheduleSkipConfirmation.remainingOccurrences, counter.value),
            onConfirm = {
                skipSchedule(scheduleSkipConfirmation.id, counter.value)
                scheduleSkipConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleSkipConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var schedulePostponeConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    var schedulePostponeError by remember { mutableStateOf(false) }
    if (schedulePostponeConfirmation != ScheduleUiModel.EMPTY && !schedulePostponeError) {
        SchedulePostponeDialog(
            date = schedulePostponeConfirmation.date.value,
            onDismiss = { schedulePostponeConfirmation = ScheduleUiModel.EMPTY },
            onConfirm = {
                if (it.date <= schedulePostponeConfirmation.date.value.date) {
                    schedulePostponeError = true
                } else {
                    postponeSchedule(schedulePostponeConfirmation.id, it)
                }
                schedulePostponeConfirmation = ScheduleUiModel.EMPTY
            }
        )
    }
    if (schedulePostponeError) {
        AlertDialog(
            onDismissRequest = {
                schedulePostponeError = false
            },
            title = { Text(stringResource(Res.string.schedule_postpone_wrong_date_title)) },
            text = { Text(stringResource(Res.string.schedule_postpone_wrong_date_message)) },
            confirmButton = {
                schedulePostponeError = false
            }
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        var contextMenuSchedule by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
        if (contextMenuSchedule != ScheduleUiModel.EMPTY) {
            val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
            ModalBottomSheet(
                onDismissRequest = {
                    contextMenuSchedule = ScheduleUiModel.EMPTY
                },
                sheetState = modalBottomSheetState,
                dragHandle = { }
            ) {
                // execute
                BottomSheetItem(
                    icon = Res.drawable.baseline_play_arrow_24,
                    text = stringResource(Res.string.schedule_execute),
                    onClick = {
                        if (needAskScheduleExecution() || contextMenuSchedule.isLastOccurrence) {
                            scheduleExecuteConfirmation = contextMenuSchedule
                        } else {
                            executeSchedule(contextMenuSchedule.id)
                        }
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // edit & execute
                BottomSheetItem(
                    icon = Res.drawable.baseline_edit_24,
                    text = stringResource(Res.string.schedule_edit_and_execute),
                    onClick = {
                        if (contextMenuSchedule.isLastOccurrence) {
                            scheduleEditAndExecuteConfirmation = contextMenuSchedule
                        } else {
                            editAndExecuteSchedule(contextMenuSchedule.id)
                        }
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // skip
                BottomSheetItem(
                    icon = Res.drawable.baseline_chevron_right_24,
                    text = stringResource(Res.string.schedule_skip),
                    onClick = {
                        scheduleSkipConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // postpone
                BottomSheetItem(
                    icon = Res.drawable.baseline_skip_next_24,
                    text = stringResource(Res.string.schedule_postpone),
                    onClick = {
                        schedulePostponeConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )

                BottomSheetSystemSpacer()
            }
        }

        val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
        val columns = remember(windowSizeClass) {
            DashboardLayout.columns(DeviceConfiguration.fromWindowSizeClass(windowSizeClass))
        }
        // Row of Columns with one shared vertical scroll (fixed column contents; no staggered grid)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard-scroll")
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KpiHeader(
                state = valuesState,
                period = period,
                onPeriodChange = onPeriodChange,
                format = format,
                onCardClick = onDashboardTransactions
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                columns.forEachIndexed { index, widgets ->
                    Column(
                        modifier = Modifier.weight(1f).testTag("dashboard-column-$index"),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        widgets.forEach { widget ->
                            when (widget) {
                                DashboardWidget.NEXT_7_DAYS -> SchedulesWidget(
                                    schedules = schedules,
                                    onClick = onScheduleClick,
                                    onLongClick = { contextMenuSchedule = it }
                                )
                                DashboardWidget.BUDGETS -> BudgetsWidget(budgets = budgets, onClick = onBudgetClick)
                                DashboardWidget.CHART -> PaceChartWidget(pace, window, chartMode, onChartModeChange)
                                DashboardWidget.CATEGORIES -> CategoriesPieWidget(categoriesPie)
                                DashboardWidget.ACCOUNTS -> AccountsWidget(
                                    accounts = accounts,
                                    onAccountClick = onAccountClick,
                                    onAllAccounts = onAllAccounts
                                )
                                DashboardWidget.RECENT_OPERATIONS -> RecentOperationsWidget(recentOperations, onOperationClick)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTitle(text: String, tag: String) {
    Text(
        modifier = Modifier
            .testTag(tag)
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        text = text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
private fun SchedulesWidget(
    schedules: ImmutableList<ScheduleUiModel>,
    onClick: (Uuid) -> Unit,
    onLongClick: (ScheduleUiModel) -> Unit
) {
    if (schedules.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        WidgetTitle(stringResource(Res.string.title_schedule), "schedules-title")
        schedules.forEach {
            key(it.id) {
                ScheduleItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    item = it,
                    onClick = { onClick(it.id) },
                    onLongClick = { onLongClick(it) }
                )
            }
        }
    }
}

@Composable
private fun BudgetsWidget(budgets: ImmutableList<BudgetUiModel>, onClick: (Uuid) -> Unit) {
    if (budgets.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        WidgetTitle(stringResource(Res.string.title_budgets), "budgets-title")
        budgets.forEach {
            key(it.id) {
                BudgetItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    name = it.name,
                    balance = it.balanceText,
                    percent = it.percent,
                    percentText = it.percentText,
                    onClick = { onClick(it.id) }
                )
            }
        }
    }
}

/** Categories pie (#81): donut of expenses by root category (top 4 + "Other"), total in the centre, legend with shares. */
@Composable
private fun CategoriesPieWidget(pie: CategoriesPieUiState) {
    if (pie.slices.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-categories"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.dashboard_widget_categories),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = size.minDimension * 0.18f
                        val inset = stroke / 2
                        var start = -90f
                        pie.slices.forEachIndexed { i, s ->
                            val sweep = s.share * 360f
                            drawArc(
                                color = pieColor(i, s),
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke)
                            )
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(pie.totalText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            stringResource(Res.string.dashboard_categories_total),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    pie.slices.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("dashboard-category-slice"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(
                                        pieColor(i, s),
                                        CircleShape
                                    )
                            )
                            Text(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp),
                                text = s.name ?: stringResource(Res.string.dashboard_categories_other),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (s.name == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${(s.share * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Mockup palette: 4 category colours, then the neutral "Other". */
private val PieColors = listOf(Color(0xFF6750A4), Color(0xFFF59E0B), Color(0xFF0EA5E9), Color(0xFFEC4899), Color(0xFFCBD5E1))

private fun pieColor(index: Int, slice: CategorySliceUiModel) =
    if (slice.name == null) PieColors.last() else PieColors[index.coerceAtMost(PieColors.lastIndex - 1)]

/** Recent operations widget (#80): last operations; transfer = one "A → B" row, received amount when currencies differ. */
@Composable
private fun RecentOperationsWidget(
    operations: ImmutableList<DashboardOperationUiModel>,
    onClick: (Uuid) -> Unit
) {
    if (operations.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-recent"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                text = stringResource(Res.string.dashboard_widget_recent_operations),
                style = MaterialTheme.typography.titleMedium
            )
            operations.forEachIndexed { index, op ->
                key(op.id) {
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    OperationRow(op, onClick = { onClick(op.id) })
                }
            }
        }
    }
}

@Composable
private fun OperationRow(op: DashboardOperationUiModel, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard-operation-${op.id}")
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f, fill = false)) {
            Text(op.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            op.subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = op.amount.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    op.isTransfer -> customColors.amountTransferColor
                    op.amount.isNegative -> customColors.amountNegativeColor
                    else -> customColors.amountPositiveColor
                },
                maxLines = 1
            )
            op.received?.let {
                Text(
                    modifier = Modifier.testTag("dashboard-operation-received"),
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Accounts widget (#79): open accounts with balances; excluded-from-balance accounts muted. */
@Composable
private fun AccountsWidget(
    accounts: DashboardAccountsUiState,
    onAccountClick: (Uuid) -> Unit,
    onAllAccounts: () -> Unit
) {
    if (accounts.items.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-accounts"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.title_accounts),
                    style = MaterialTheme.typography.titleMedium
                )
                if (accounts.hasMore) {
                    TextButton(modifier = Modifier.testTag("dashboard-accounts-all"), onClick = onAllAccounts) {
                        Text(stringResource(Res.string.dashboard_all_count, accounts.openCount))
                    }
                }
            }
            accounts.items.forEachIndexed { index, account ->
                key(account.id) {
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    AccountRow(account = account, onClick = { onAccountClick(account.id) })
                }
            }
        }
    }
}

@Composable
private fun AccountRow(account: DashboardAccountUiModel, onClick: () -> Unit) {
    val alpha = if (account.muted) .5f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard-account-${account.id}")
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(alpha),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = account.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            modifier = Modifier.padding(start = 12.dp),
            text = account.balance.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (account.balance.isNegative) customColors.amountNegativeColor
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** Stand-in for a widget that isn't built yet (#76). */
@Composable
private fun PlaceholderWidget(widget: DashboardWidget, title: StringResource) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-placeholder-${widget.name}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                modifier = Modifier.padding(top = 8.dp),
                text = stringResource(Res.string.dashboard_widget_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun PreviewDashboardScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DashboardContent(
            valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
            format = { "$$it" },
            schedules = persistentListOf(
                ScheduleUiModel(id = Uuid.new()),
                ScheduleUiModel(id = Uuid.new()),
                ScheduleUiModel(id = Uuid.new())
            ),
            budgets = persistentListOf(
                BudgetUiModel.Empty.copy(
                    id = Uuid.new(),
                    name = "Launch",
                    percent = .7f,
                    balanceText = "$-142.55"
                ),
                BudgetUiModel.Empty.copy(
                    id = Uuid.new(),
                    name = "Fun",
                    percent = .12f,
                    balanceText = "$-10.55"
                )
            ),
            onDashboardTransactions = {},
            needAskScheduleExecution = { false },
            executeSchedule = {},
            editAndExecuteSchedule = {},
            getNextPayDate = { _, _ -> "" },
            skipSchedule = { _, _ -> },
            postponeSchedule = { _, _ -> },
            onScheduleClick = {},
            onBudgetClick = {}
        )
    }
}
