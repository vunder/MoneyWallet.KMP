package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.baseline_delete_24
import moneywallet.reports.generated.resources.baseline_info_24
import moneywallet.reports.generated.resources.dialog_no
import moneywallet.reports.generated.resources.receiver_delete
import moneywallet.reports.generated.resources.report_delete_message
import moneywallet.reports.generated.resources.report_delete_title
import moneywallet.reports.generated.resources.reports_group_custom
import moneywallet.reports.generated.resources.reports_group_standard
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.navigation.sharedNavBounds
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

@Composable
fun ReportsScreen(
    modifier: Modifier = Modifier,
    reports: ImmutableList<ReportPresenter>,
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

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        val customReports = reports.filter { !it.configName.isNullOrBlank() }
        if (customReports.isNotEmpty())
            stickyHeader {
                ReportGroupHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    groupName = stringResource(Res.string.reports_group_custom)
                )
            }
        items(
            count = customReports.size,
            key = { customReports[it].reportType.name + customReports[it].configName }
        ) {
            ReportItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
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
                    groupName = stringResource(Res.string.reports_group_standard)
                )
            }
        items(
            count = standardReports.size,
            key = { standardReports[it].reportType.name }
        ) {
            ReportItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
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

/** Shared element key of a report title, animated from the reports list to the report screen */
data class ReportTitleSharedKey(val reportType: String, val configName: String)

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
                .padding(start = 8.dp)
                .sharedNavBounds(
                    ReportTitleSharedKey(presenter.reportType.name, presenter.configName ?: "")
                ),
            maxLines = 1,
            softWrap = false,
            fontSize = 24.sp,
            text = presenter.name.text(),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            modifier = Modifier
                .padding(start = 8.dp),
            fontSize = 16.sp,
            text = presenter.description.text(),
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
    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = modalBottomSheetState,
        dragHandle = { }
    ) {
        Text(
            modifier = Modifier
                .padding(10.dp)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            text = presenter.name.text()
        )

        BottomSheetDivider()

        val scope = rememberCoroutineScope()
        BottomSheetItem(
            icon = Res.drawable.baseline_delete_24,
            text = stringResource(Res.string.receiver_delete),
            onClick = {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onRemoveReport()
                    }
                }
        )

        BottomSheetSystemSpacer()
    }
}

@Composable
fun ReportRemoveDialog(
    presenter: ReportPresenter,
    onConfirm: (ReportPresenter) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        icon = { Icon(painterResource(Res.drawable.baseline_info_24), contentDescription = null) },
        title = { Text(stringResource(Res.string.report_delete_title)) },
        text = { Text(stringResource(Res.string.report_delete_message, presenter.name.text())) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(presenter) }) {
                Text(stringResource(Res.string.receiver_delete))
            }
        },
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    )
}
