package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

//import app.cash.paging.compose.LazyPagingItems
//import app.cash.paging.compose.collectAsLazyPagingItems
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.toInstant
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_check_24
import moneywallet.composeapp.generated.resources.baseline_clear_24
import moneywallet.composeapp.generated.resources.baseline_info_outlined_24
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.getSafeDateFormat
import ru.alexeystarchikov.moneywallet.helpers.getSafeTimeFormat
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.paging.LazyPagingItems
import ru.alexeystarchikov.moneywallet.paging.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationLogViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.abs
import kotlin.uuid.Uuid

@Composable
fun SynchronizationLogScreen(modifier: Modifier = Modifier) {
    val snackbarHostState = LocalSnackbarHostState.current
    val viewModel: SynchronizationLogViewModel = koinViewModel()
    val logItems = viewModel.log.collectAsLazyPagingItems()
    val coroutineScope = rememberCoroutineScope()

    SynchronizationLogContent(modifier = modifier, logItems = logItems) { id ->
        coroutineScope.launch {
            val syncResult = viewModel.getSyncResult(id)
            if (syncResult.isNotBlank()) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = syncResult,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }
}

@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
fun SynchronizationLogContent(
    modifier: Modifier = Modifier,
    logItems: LazyPagingItems<Work>,
    onItemClick: (Uuid) -> Unit
) {
    val dateFormat = remember { currentPlatform.shortDateFormat.getSafeDateFormat() }
    val timeFormat = remember { currentPlatform.shortTimeFormat.getSafeTimeFormat() }
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        items(
            count = logItems.itemCount,
            key = { logItems[it]?.id ?: Uuid.new() }
        ) { index ->
            logItems[index]?.let { logItem ->
                LogItem(
                    data = logItem,
                    dateFormatProvider = {
                        "${dateFormat.format(it.date)} ${timeFormat.format(it.time)}"
                    },
                    onClick = { id -> onItemClick(id) }
                )
            }
        }
    }
}

@Composable
private fun LogItem(
    data: Work,
    dateFormatProvider: (LocalDateTime) -> String,
    onClick: (Uuid) -> Unit
) {
    ListItem(
        modifier = Modifier.clickable { onClick(data.id) },
        headlineContent = {
            Text(text = dateFormatProvider(data.startDate))
        },
        overlineContent = {
            if (data.finishDate != null) {
                val duration = getVConfDuration(
                    data.startDate.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds(),
                    data.finishDate!!.toInstant(TimeZone.currentSystemDefault())
                        .toEpochMilliseconds()
                )
                Text(text = duration)
            }
        },
        supportingContent = {
            Text(text = data.type.name)
        },
        trailingContent = {
            Icon(
                modifier = Modifier.fillMaxHeight(),
                painter = painterResource(
                    when (data.status) {
                        Status.Success -> Res.drawable.baseline_check_24
                        Status.Failure -> Res.drawable.baseline_clear_24
                        else -> Res.drawable.baseline_info_outlined_24
                    }
                ),
                contentDescription = null,
                tint = when (data.status) {
                    Status.Success -> customColors.amountPositiveColor
                    Status.Failure -> MaterialTheme.colorScheme.error
                    else -> customColors.todayColor
                }
            )
        }
    )
}

@Preview
@Composable
private fun PreviewSynchronizationLogContent() {
    AppTheme {
        SynchronizationLogContent(
            logItems = flowOf(
                PagingData.from(
                    listOf(
                        Work(Uuid.new(), type = LaunchType.Periodical),
                        Work(Uuid.new(), type = LaunchType.Manual),
                        Work(Uuid.new(), type = LaunchType.Auto),
                        Work(Uuid.new(), status = Status.Failure),
                        Work(Uuid.new(), status = Status.Success)
                    )
                )
            ).collectAsLazyPagingItems()
        ) {}
    }
}

@Preview(heightDp = 80)
@Composable
private fun PreviewLogItem() {
    AppTheme {
        LogItem(
            data = Work(
                startDate = currentLocalDateTime().let {
                    it.date.atTime(it.hour, it.minute - 17)
                },
                finishDate = currentLocalDateTime(),
                type = LaunchType.Manual,
                status = Status.Unknown
            ),
            dateFormatProvider = LocalDateTime.Formats.ISO::format,
            onClick = {}
        )
    }
}

private fun getVConfDuration(startTime: Long, endTime: Long): String {
    val duration = abs(endTime - startTime)
    if (duration <= 0) {
        return "00:00:00"
    } /*from ww w.j a v  a2 s  .  co  m*/
    val h = duration / 60 / 60 / 1000
    val moH = duration % (60 * 60 * 1000)
    val m = moH / 60 / 1000
    val moM = moH % (60 * 1000)
    val s = moM / 1000
    val sb = StringBuilder(20)
    if (h < 10) {
        sb.append(0)
    }
    sb.append(h)
    sb.append(":")
    if (m < 10) {
        sb.append(0)
    }
    sb.append(m)
    sb.append(":")
    if (s < 10) {
        sb.append(0)
    }
    sb.append(s)
    return sb.toString()
}
