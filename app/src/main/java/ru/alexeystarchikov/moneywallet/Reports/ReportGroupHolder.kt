package ru.alexeystarchikov.moneywallet.Reports

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R

internal class ReportGroupHolder(
    inflater: LayoutInflater,
    parent: ViewGroup
) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_group, parent, false)) {
    private val mTitle: TextView = itemView.findViewById(R.id.report_group_title)

    fun bind(isCustomReport: Boolean) {
        mTitle.setText(if (isCustomReport) R.string.reports_group_custom else R.string.reports_group_standard)
    }
}
