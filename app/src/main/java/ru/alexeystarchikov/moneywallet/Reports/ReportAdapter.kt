package ru.alexeystarchikov.moneywallet.Reports

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import java.util.*

class ReportAdapter(
    private val onClickHandler: (selected: ReportPresenter) -> Unit,
    private val onContextMenuHandler: (selected: ReportPresenter) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private val mItems: MutableList<CustomReportItem> = ArrayList()

    fun setItems(
        reports: List<ReportPresenter>,
        addHeaders: Boolean = true
    ) {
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
        notifyItemRangeChanged(0, mItems.size)
    }

    override fun getItemCount(): Int = mItems.size

    override fun getItemViewType(position: Int): Int =
        if (mItems[position].isHeader) 0
        else 1

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = mItems[position]
        if (item.isHeader) {
            (holder as ReportGroupHolder).bind((item as ReportGroup).isCustom)
        } else {
            (holder as ReportItemHolder).bind((item as ReportItem).presenter)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) ReportGroupHolder(layoutInflater, parent) else ReportItemHolder(
            layoutInflater,
            parent,
            onClickHandler,
            onContextMenuHandler
        )
    }

    override fun getAdapterData(): List<*> = mItems
}
