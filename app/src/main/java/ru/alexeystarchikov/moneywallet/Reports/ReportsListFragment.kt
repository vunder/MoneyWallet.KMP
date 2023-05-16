package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.brandongogetap.stickyheaders.StickyLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportListReportsBinding
import javax.inject.Inject

@AndroidEntryPoint
class ReportsListFragment : FragmentBase() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mViewModel: ReportsViewModel? = null
    private var _binding: FragmentReportListReportsBinding? = null
    private val binding get() = _binding!!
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportListReportsBinding.inflate(inflater, container, false)

        adapter = ReportAdapter(
            { mViewModel?.selectReport(it) },
            { presenter ->
                requireActivity().supportFragmentManager.let {
                    ReportMenuBottomSheetFragment.newInstance(presenter).apply {
                        onDelete = ::delete
                        show(it, tag)
                    }
                }
            }
        )
//        if (mViewModel?.reports?.value != null)
//            firstTime = false
        binding.reportsRecyclerView.layoutManager = StickyLayoutManager(context, adapter).apply {
            elevateHeaders(true)
        }
        binding.reportsRecyclerView.adapter = adapter

        return binding.root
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
                            val presenter = ReportWidgetConfigureActivity.load(requireContext(), widgetId)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(): ReportsListFragment =
            ReportsListFragment().apply {
            }
    }
}
