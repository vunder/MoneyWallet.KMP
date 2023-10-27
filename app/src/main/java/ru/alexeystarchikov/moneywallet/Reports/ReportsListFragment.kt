package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen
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

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun ComposableContent() {
        val reports by mViewModel!!.reports.collectAsStateWithLifecycle(initialValue = persistentListOf())

        ReportsScreen(
            reports = reports,
            onDeleteReport = { mViewModel?.deleteCustomReport(it, requireContext()) },
            onSelectReport = { mViewModel?.selectReport(it) }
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

    companion object {
        fun newInstance(): ReportsListFragment =
            ReportsListFragment().apply {
            }
    }
}
