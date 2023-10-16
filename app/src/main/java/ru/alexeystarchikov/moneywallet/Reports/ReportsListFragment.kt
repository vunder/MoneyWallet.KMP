package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.filterNotNull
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
    private var adapter: ReportAdapter? = null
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
                ReportItem(customReports[it]) { presenter ->
                    mViewModel?.selectReport(presenter)
                }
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
                ReportItem(standardReports[it]) { presenter ->
                    mViewModel?.selectReport(presenter)
                }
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

    @Composable
    fun ReportItem(presenter: ReportPresenter, onClick: (ReportPresenter) -> Unit) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick(presenter) }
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                mViewModel!!.reports.filterNotNull().collect {
                    adapter?.setItems(it)
                    if (firstTime) {
                        val widgetId = activity?.intent?.getIntExtra(
                            AppWidgetManager.EXTRA_APPWIDGET_ID,
                            AppWidgetManager.INVALID_APPWIDGET_ID
                        )
                            ?: AppWidgetManager.INVALID_APPWIDGET_ID
                        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            val presenter =
                                ReportWidgetConfigureActivity.load(requireContext(), widgetId)
                            if (presenter != null) {
                                for (p in it) {
                                    if (p.ReportType == presenter.ReportType && p.ConfigName == presenter.ConfigName) {
                                        mViewModel?.selectReport(p)
                                        break
                                    }
                                }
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
