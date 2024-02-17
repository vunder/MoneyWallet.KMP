package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.collections.immutable.PersistentList
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReportsScreen(
    reports: PersistentList<ReportPresenter>,
    onDeleteReport: (ReportPresenter) -> Unit,
    onSelectReport: (ReportPresenter) -> Unit
) {
    var openBottomSheet by remember { mutableStateOf(false) }
    var contextMenuReport by remember { mutableStateOf<ReportPresenter?>(null) }
    var openAlertDialogState by remember { mutableStateOf(false) }

    if (openBottomSheet) {
        BottomSheet(
            presenter = contextMenuReport!!,
            onDismiss = {
                openBottomSheet = false
                contextMenuReport = null
            },
            onRemoveReport = {
                openBottomSheet = false
                // show delete dialog
                openAlertDialogState = true
            }
        )
    }

    if (openAlertDialogState)
        ReportRemoveDialog(
            presenter = contextMenuReport!!,
            onConfirm = {
                onDeleteReport(contextMenuReport!!)
                openAlertDialogState = false
                contextMenuReport = null
            },
            onDismiss = {
                openAlertDialogState = false
                contextMenuReport = null
            }
        )

    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        val customReports = reports.filter { !it.configName.isNullOrBlank() }
        if (customReports.isNotEmpty())
            stickyHeader {
                ReportGroupHeader(
                    modifier = Modifier.fillMaxWidth().animateItemPlacement(),
                    groupName = stringResource(id = R.string.reports_group_custom)
                )
            }
        items(
            count = customReports.size,
            key = { customReports[it].reportType.name + customReports[it].configName }
        ) {
            ReportItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItemPlacement(),
                presenter = customReports[it],
                onClick = { presenter -> onSelectReport(presenter) },
                onShowMenu = { presenter ->
                    contextMenuReport = presenter
                    openBottomSheet = true
                }
            )
        }

        val standardReports = reports.filter { it.configName.isNullOrBlank() }
        if (standardReports.isNotEmpty())
            stickyHeader {
                ReportGroupHeader(
                    modifier = Modifier.fillMaxWidth(),
                    groupName = stringResource(id = R.string.reports_group_standard)
                )
            }
        items(
            count = standardReports.size,
            key = { standardReports[it].reportType.name }
        ) {
            ReportItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItemPlacement(),
                presenter = standardReports[it],
                onClick = { presenter -> onSelectReport(presenter) },
                onShowMenu = { presenter ->
                    contextMenuReport = presenter
                    openBottomSheet = true
                }
            )
        }
    }
}

@Composable
fun ReportGroupHeader(modifier: Modifier = Modifier, groupName: String) {
    Text(
        modifier = modifier
            .background(color = MaterialTheme.colorScheme.primary)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        text = groupName,
        fontSize = 26.sp,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        textAlign = TextAlign.Center
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReportItem(
    modifier: Modifier = Modifier,
    presenter: ReportPresenter,
    onClick: (ReportPresenter) -> Unit,
    onShowMenu: (ReportPresenter) -> Unit
) {
    Column(
        modifier = modifier
            .combinedClickable(
                onClick = { onClick(presenter) },
                onLongClick = {
                    if (!presenter.configName.isNullOrBlank())
                        onShowMenu(presenter)
                }
            )
            .padding(8.dp)
    ) {
        Text(
            modifier = Modifier
                .padding(start = 8.dp),
            maxLines = 1,
            fontSize = 24.sp,
            text = presenter.name,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            modifier = Modifier
                .padding(start = 8.dp),
            maxLines = 1,
            fontSize = 16.sp,
            text = presenter.description ?: "",
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    presenter: ReportPresenter,
    onDismiss: () -> Unit,
    onRemoveReport: () -> Unit
) {
    val modalBottomSheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = modalBottomSheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Text(
            modifier = Modifier
                .padding(10.dp)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            text = presenter.name
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            thickness = 2.dp
        )

        val scope = rememberCoroutineScope()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onRemoveReport()
                    }
                }
                .padding(12.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null)
            Text(
                modifier = Modifier.padding(start = 8.dp),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                text = stringResource(id = R.string.receiver_delete)
            )
        }
    }
}

@Composable
fun ReportRemoveDialog(
    presenter: ReportPresenter,
    onConfirm: (ReportPresenter) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        icon = { Icon(imageVector = Icons.Default.Info, contentDescription = null) },
        title = { Text(stringResource(id = R.string.report_delete_title)) },
        text = { Text(stringResource(id = R.string.report_delete_message, presenter.name)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(presenter) }) {
                Text(stringResource(id = R.string.receiver_delete))
            }
        },
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    )
}
