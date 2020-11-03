package ru.alexeystarchikov.moneywallet.Reports

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportListReportsBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import java.util.*
import javax.inject.Inject

class ReportsListFragment : Fragment() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mViewModel: ReportsViewModel? = null
    private var _binding: FragmentReportListReportsBinding? = null
    private val binding get() = _binding!!
    private var adapter: ReportAdapter? = null
    private var firstTime = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(requireActivity(), mViewModelFactory).get(ReportsViewModel::class.java)
        firstTime = true
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportListReportsBinding.inflate(inflater, container, false)
        updateUI()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mViewModel!!.reports.observe(viewLifecycleOwner) {
            adapter?.setItems(it, requireContext(), firstTime)
            firstTime = false
        }
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        if (adapter == null)
            return super.onContextItemSelected(item)

        val position: Int
        position = try {
            adapter!!.position
        } catch (e: Exception) {
            logError(e, "ReportsListFragment.onContextItemSelected")
            return super.onContextItemSelected(item)
        }
        if (item.itemId == R.id.report_item_menu_delete && context != null) {
            val reportItem = adapter!!.adapterData[position] as ReportItem
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.report_delete_title)
                .setMessage(String.format(getString(R.string.report_delete_message), reportItem.Presenter.Name))
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.receiver_delete) { _: DialogInterface?, _: Int -> mViewModel!!.deleteCustomReport(reportItem.Presenter) }
                .show()
            return true
        }
        return super.onContextItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateUI() {
        adapter = ReportAdapter(mViewModel!!, requireActivity(), firstTime)
        if (mViewModel!!.reports.value != null)
            firstTime = false
        binding.reportsRecyclerView.layoutManager = StickyLayoutManager(context, adapter).apply {
            elevateHeaders(true)
        }
        binding.reportsRecyclerView.adapter = adapter
    }

    private open class CustomReportItem {
        var isHeader = false
    }

    private class ReportGroup(val IsCustom: Boolean) : CustomReportItem(), StickyHeader {
        init {
            isHeader = true
        }
    }

    private class ReportItem(val Presenter: ReportPresenter) : CustomReportItem()

    private class ReportItemHolder(
        inflater: LayoutInflater, parent: ViewGroup, private val click: ((selected: ReportPresenter) -> Unit), private val activity: Activity
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report, parent, false)), OnCreateContextMenuListener {

        private lateinit var presenter: ReportPresenter
        private val mName: TextView = itemView.findViewById(R.id.report_name)
        private val mDescription: TextView = itemView.findViewById(R.id.report_description)

        fun bind(presenter: ReportPresenter) {
            this.presenter = presenter
            mName.text = presenter.Name
            mDescription.text = presenter.Description
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu?, view: View?,
                                         contextMenuInfo: ContextMenuInfo?) {
            if (!presenter.ConfigName.isNullOrBlank()) {
                val inflater = activity.menuInflater
                inflater.inflate(R.menu.context_menu_report_item, contextMenu)
            }
        }

        init {
            itemView.setOnClickListener { click(presenter) }
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private class ReportGroupHolder(inflater: LayoutInflater, parent: ViewGroup) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_group, parent, false)) {
        private val mTitle: TextView = itemView.findViewById(R.id.report_group_title)

        fun bind(isCustomReport: Boolean) {
            mTitle.setText(if (isCustomReport) R.string.reports_group_custom else R.string.reports_group_standard)
        }
    }

    class ReportAdapter(private val viewModel: ReportsViewModel, private val activity: Activity, firstTime: Boolean) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
        var position = 0
        private val mItems: MutableList<CustomReportItem> = ArrayList()
        private val widgetId = activity.intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        fun setItems(reports: List<ReportPresenter>, context: Context, firstTime: Boolean, addHeaders: Boolean = true) {
            mItems.clear()
            //Adding custom reports
            mItems.addAll(reports.filter { !it.ConfigName.isNullOrBlank() }.map { ReportItem(it) })
            //Inserting custom header
            if (addHeaders && mItems.isNotEmpty()) {
                mItems.add(0, ReportGroup(true))
            }
            //Adding header for standard reports
            if (addHeaders)
                mItems.add(ReportGroup(false))
            //Adding standard reports
            mItems.addAll(reports.filter { it.ConfigName.isNullOrBlank() }.map { ReportItem(it) })
            notifyDataSetChanged()
            if (firstTime && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val presenter = ReportWidgetConfigureActivity.load(context, widgetId)
                if (presenter != null) {
                    for (p in reports) {
                        if (p.ReportType == presenter.ReportType && p.ConfigName != presenter.ConfigName) {
                            viewModel.selectReport(p)
                            break
                        }
                    }
                }
            }
        }

        override fun getItemCount(): Int = mItems.size

        override fun getItemViewType(position: Int): Int =
            if (mItems[position].isHeader) 0
            else 1

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = mItems[position]
            if (item.isHeader) {
                (holder as ReportGroupHolder).bind((item as ReportGroup).IsCustom)
            } else {
                (holder as ReportItemHolder).bind((item as ReportItem).Presenter)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            val viewHolder: RecyclerView.ViewHolder = if (viewType == 0) ReportGroupHolder(layoutInflater, parent) else ReportItemHolder(layoutInflater, parent, viewModel::selectReport, activity)
            viewHolder.itemView.setOnLongClickListener {
                position = viewHolder.bindingAdapterPosition
                false
            }
            return viewHolder
        }

        override fun getAdapterData(): List<*> = mItems

        init {
            viewModel.reports.value?.let { setItems(it, activity, firstTime) }
        }
    }

    companion object {
        fun newInstance(): ReportsListFragment {
            val fragment = ReportsListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
