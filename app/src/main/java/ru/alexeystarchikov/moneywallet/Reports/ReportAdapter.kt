package ru.alexeystarchikov.moneywallet.Reports

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import java.util.*

class ReportAdapter(
    private val onClickHandler: (selected: ReportPresenter) -> Unit,
    private val onContextMenuHandler: (selected: ReportPresenter) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private var mItems = emptyList<CustomReportItem>()

    fun setItems(
        reports: List<ReportPresenter>,
        addHeaders: Boolean = true
    ) {
        val items = ArrayList<CustomReportItem>()
        //Adding custom reports
        items.addAll(reports.filter { !it.ConfigName.isNullOrBlank() }.map { ReportItem(it) })
        //Inserting custom header
        if (addHeaders && items.isNotEmpty()) {
            items.add(0, ReportGroup(true))
        }
        //Adding header for standard reports
        if (addHeaders)
            items.add(ReportGroup(false))
        //Adding standard reports
        items.addAll(reports.filter { it.ConfigName.isNullOrBlank() }.map { ReportItem(it) })

        val diffResult = DiffUtil.calculateDiff(ReportDiffCallback(mItems, items))
        mItems = items.toList()
        diffResult.dispatchUpdatesTo(this)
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

    private class ReportDiffCallback(
        val oldItems: List<CustomReportItem>,
        var newItems: List<CustomReportItem>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition] == newItems[newItemPosition]

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val classTheSame =
                oldItems[oldItemPosition].javaClass == newItems[newItemPosition].javaClass
            if (classTheSame) {
                if (oldItems[oldItemPosition] is ReportGroup) {
                    return (oldItems[oldItemPosition] as ReportGroup).isCustom ==
                            (newItems[newItemPosition] as ReportGroup).isCustom
                }
                if (oldItems[oldItemPosition] is ReportItem) {
                    return (oldItems[oldItemPosition] as ReportItem).presenter.ReportType ==
                            (newItems[newItemPosition] as ReportItem).presenter.ReportType
                            && (oldItems[oldItemPosition] as ReportItem).presenter.ConfigName ==
                            (newItems[newItemPosition] as ReportItem).presenter.ConfigName
                            && (oldItems[oldItemPosition] as ReportItem).presenter.Name ==
                            (newItems[newItemPosition] as ReportItem).presenter.Name
                            && (oldItems[oldItemPosition] as ReportItem).presenter.Description ==
                            (newItems[newItemPosition] as ReportItem).presenter.Description
                }
            }
            return false
        }
    }
}
