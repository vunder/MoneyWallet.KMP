package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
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
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportListReportsBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import java.util.*
import javax.inject.Inject

class ReportsListFragment : Fragment() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mViewModel: ReportsViewModel? = null
    private lateinit var binding: FragmentReportListReportsBinding
    private var firstTime = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(requireActivity(), mViewModelFactory).get(ReportsViewModel::class.java)
        firstTime = true
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentReportListReportsBinding.inflate(inflater, container, false)
        updateUI()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = binding.reportsRecyclerView.adapter as ReportAdapter?
        if (adapter != null) {
            mViewModel!!.reports.observe(viewLifecycleOwner, { reports: List<ReportPresenter> -> adapter.setItems(reports) })
        }
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val adapter = binding.reportsRecyclerView.adapter as ReportAdapter?
            ?: return super.onContextItemSelected(item)
        val position: Int
        position = try {
            adapter.position
        } catch (e: Exception) {
            logError(e, "ReportsListFragment.onContextItemSelected")
            return super.onContextItemSelected(item)
        }
        if (item.itemId == R.id.report_item_menu_delete && context != null) {
            val reportItem = adapter.adapterData[position] as ReportItem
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

    private fun updateUI() {
        val adapter = ReportAdapter(mViewModel!!.reports.value)
        val layoutManager = StickyLayoutManager(context, adapter)
        layoutManager.elevateHeaders(true)
        binding.reportsRecyclerView.layoutManager = layoutManager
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

    private inner class ReportItemHolder(inflater: LayoutInflater, parent: ViewGroup) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report, parent, false)), View.OnClickListener, OnCreateContextMenuListener {
        private var mPresenter: ReportPresenter? = null
        private val mName: TextView = itemView.findViewById(R.id.report_name)
        private val mDescription: TextView = itemView.findViewById(R.id.report_description)

        fun bind(presenter: ReportPresenter) {
            mPresenter = presenter
            mName.text = presenter.Name
            mDescription.text = presenter.Description
        }

        override fun onClick(view: View) {
            mViewModel!!.selectReport(mPresenter!!)
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu, view: View,
                                         contextMenuInfo: ContextMenuInfo) {
            if (!isEmpty(mPresenter!!.ConfigName) && activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_report_item, contextMenu)
            }
        }

        init {
            itemView.setOnClickListener(this)
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private inner class ReportGroupHolder(inflater: LayoutInflater, parent: ViewGroup) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_group, parent, false)) {
        private val mTitle: TextView = itemView.findViewById(R.id.report_group_title)

        fun bind(isCustomReport: Boolean) {
            mTitle.text = getString(
                if (isCustomReport) R.string.reports_group_custom else R.string.reports_group_standard)
        }
    }

    inner class ReportAdapter(reports: List<ReportPresenter>?) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
        private val mItems: MutableList<CustomReportItem> = ArrayList()
        var position = 0
        fun setItems(reports: List<ReportPresenter>) {
            mItems.clear()
            //Adding custom reports
            for (presenter in reports) {
                if (!isEmpty(presenter.ConfigName)) {
                    mItems.add(ReportItem(presenter))
                }
            }
            //Inserting custom header
            if (mItems.size > 0) {
                mItems.add(0, ReportGroup(true))
            }
            //Adding header for standard reports
            mItems.add(ReportGroup(false))
            //Adding standard reports
            for (presenter in reports) {
                if (isEmpty(presenter.ConfigName)) {
                    mItems.add(ReportItem(presenter))
                }
            }
            notifyDataSetChanged()
            if (firstTime) {
                firstTime = false
                val id = activity?.intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: 0
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val presenter = ReportWidgetConfigureActivity.load(activity, id)
                    if (presenter != null) {
                        for (p in reports) {
                            if (p.ReportType == presenter.ReportType && !textChanged(p.ConfigName, presenter.ConfigName)) {
                                mViewModel!!.selectReport(p)
                                break
                            }
                        }
                    }
                }
            }
        }

        override fun getItemCount(): Int {
            return mItems.size
        }

        override fun getItemViewType(position: Int): Int {
            val item = mItems[position]
            return if (item.isHeader) 0 else 1
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = mItems[position]
            if (item.isHeader) {
                (holder as ReportGroupHolder).bind((item as ReportGroup).IsCustom)
            } else {
                (holder as ReportItemHolder).bind((item as ReportItem).Presenter)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(context)
            val viewHolder: RecyclerView.ViewHolder = if (viewType == 0) ReportGroupHolder(layoutInflater, parent) else ReportItemHolder(layoutInflater, parent)
            viewHolder.itemView.setOnLongClickListener {
                position = viewHolder.bindingAdapterPosition
                false
            }
            return viewHolder
        }

        override fun getAdapterData(): List<*> {
            return mItems
        }

        init {
            reports?.let { setItems(it) }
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
