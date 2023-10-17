package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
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
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import javax.inject.Inject

@AndroidEntryPoint
class ReportsListFragment : ComposableFragmentBase() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mViewModel: ReportsViewModel? = null
    private var firstTime = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mViewModel = ViewModelProvider(
            requireActivity(),
            mViewModelFactory
        )[ReportsViewModel::class.java]
        firstTime = true
    }

//    override fun onCreateView(
//        inflater: LayoutInflater,
//        container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentReportListReportsBinding.inflate(inflater, container, false)
//
//        adapter = ReportAdapter(
//            { mViewModel?.selectReport(it) },
//            { presenter ->
//                requireActivity().supportFragmentManager.let {
//                    ReportMenuBottomSheetFragment.newInstance(presenter).apply {
//                        onDelete = ::delete
//                        show(it, tag)
//                    }
//                }
//            }
//        )
////        if (mViewModel?.reports?.value != null)
////            firstTime = false
//        binding.reportsRecyclerView.layoutManager = StickyLayoutManager(context, adapter).apply {
//            elevateHeaders(true)
//        }
//        binding.reportsRecyclerView.adapter = adapter
//
//        return binding.root
//    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun ComposableContent() {
        val reports by mViewModel!!.reports.collectAsStateWithLifecycle(initialValue = persistentListOf())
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
//                    mViewModel?.deleteCustomReport(
//                        contextMenuReport!!,
//                        requireContext()
//                    )
                    openAlertDialogState = false
                    contextMenuReport = null
                },
                onDismiss = {
                    openAlertDialogState = false
                    contextMenuReport = null
                }
            )

        LazyColumn {
            val customReports = reports.filter { !it.ConfigName.isNullOrBlank() }
            stickyHeader {
                ReportGroupHeader(
                    groupName = stringResource(id = R.string.reports_group_custom)
                )
            }
            items(
                count = customReports.size,
                key = { customReports[it].ConfigName ?: "" }
            ) {
                ReportItem(
                    presenter = customReports[it],
                    onClick = { presenter -> mViewModel?.selectReport(presenter) },
                    onShowMenu = { presenter ->
                        contextMenuReport = presenter
                        openBottomSheet = true
                    }
                )
            }

            val standardReports = reports.filter { it.ConfigName.isNullOrBlank() }
            stickyHeader {
                ReportGroupHeader(
                    groupName = stringResource(id = R.string.reports_group_standard)
                )
            }
            items(
                count = standardReports.size,
                key = { standardReports[it].ReportType.name }
            ) {
                ReportItem(
                    presenter = standardReports[it],
                    onClick = { presenter -> mViewModel?.selectReport(presenter) },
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
                .fillMaxWidth()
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
        presenter: ReportPresenter,
        onClick: (ReportPresenter) -> Unit,
        onShowMenu: (ReportPresenter) -> Unit
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onClick(presenter) },
                    onLongClick = {
                        if (!presenter.ConfigName.isNullOrBlank())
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
                text = presenter.Name,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                modifier = Modifier
                    .padding(start = 8.dp),
                maxLines = 1,
                fontSize = 16.sp,
                text = presenter.Description ?: "",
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
                text = presenter.Name
            )

            Divider(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                thickness = 2.dp
            )

            val scope = rememberCoroutineScope()
            Row(
                modifier = Modifier.clickable {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onRemoveReport()
                    }
                }
            ) {
                IconButton(onClick = {}) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                }
                Text(
                    modifier = Modifier.padding(vertical = 12.dp),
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
            text = { Text(stringResource(id = R.string.report_delete_message, presenter.Name)) },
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                mViewModel!!.reports.collect { reports ->
                    if (firstTime) {
                        val widgetId = activity?.intent?.getIntExtra(
                            AppWidgetManager.EXTRA_APPWIDGET_ID,
                            AppWidgetManager.INVALID_APPWIDGET_ID
                        )
                            ?: AppWidgetManager.INVALID_APPWIDGET_ID
                        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            ReportWidgetConfigureActivity.load(requireContext(), widgetId)
                                ?.let { presenter ->
                                    reports
                                        .firstOrNull { p -> p.ReportType == presenter.ReportType && p.ConfigName == presenter.ConfigName }
                                        ?.let { p -> mViewModel?.selectReport(p) }
                                }
                        }
                    }
                    firstTime = false
                }
            }
        }
    }

    private fun delete(presenter: ReportPresenter) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.report_delete_title)
            .setMessage(getString(R.string.report_delete_message, presenter.Name))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.receiver_delete) { _, _ ->
                mViewModel?.deleteCustomReport(presenter, requireContext())
            }
            .show()
    }

    companion object {
        fun newInstance(): ReportsListFragment =
            ReportsListFragment().apply {
            }
    }
}
