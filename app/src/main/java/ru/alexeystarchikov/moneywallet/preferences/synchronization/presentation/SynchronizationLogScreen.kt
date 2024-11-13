package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.benasher44.uuid.Uuid
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.atTime
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationLogViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.text.DateFormat
import kotlin.math.abs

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

@Composable
fun SynchronizationLogContent(
    modifier: Modifier = Modifier,
    logItems: LazyPagingItems<Work>,
    onItemClick: (Uuid) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        val format = DateFormat.getDateTimeInstance()
        items(
            count = logItems.itemCount,
            key = { logItems[it]?.id ?: Uuid.randomUUID() }
        ) { index ->
            logItems[index]?.let { logItem ->
                LogItem(
                    data = logItem,
                    dateFormatProvider = format::format,
                    onClick = { id -> onItemClick(id) }
                )
            }
        }
    }
}

@Composable
private fun LogItem(
    data: Work,
    dateFormatProvider: (java.util.Date) -> String,
    onClick: (Uuid) -> Unit
) {
    ListItem(
        modifier = Modifier.clickable { onClick(data.id) },
        headlineContent = {
            Text(text = dateFormatProvider(data.startDate.toDate()))
        },
        overlineContent = {
            if (data.finishDate != null) {
                val duration = getVConfDuration(
                    data.startDate.toDate().time,
                    data.finishDate!!.toDate().time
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
                imageVector = when (data.status) {
                    Status.Success -> Icons.Default.Check
                    Status.Failure -> Icons.Default.Clear
                    else -> Icons.Outlined.Info
                },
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
                        Work(Uuid.randomUUID(), type = LaunchType.Periodical),
                        Work(Uuid.randomUUID(), type = LaunchType.Manual),
                        Work(Uuid.randomUUID(), type = LaunchType.Auto),
                        Work(Uuid.randomUUID(), status = Status.Failure),
                        Work(Uuid.randomUUID(), status = Status.Success)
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
            dateFormatProvider = DateFormat.getDateTimeInstance()::format,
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
    val sb = StringBuffer(20)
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
