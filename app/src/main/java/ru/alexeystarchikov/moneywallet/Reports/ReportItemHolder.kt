package ru.alexeystarchikov.moneywallet.Reports

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

internal class ReportItemHolder(
    inflater: LayoutInflater,
    parent: ViewGroup,
    private val click: (selected: ReportPresenter) -> Unit,
    private val onContextMenuHandler: (selected: ReportPresenter) -> Unit
) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report, parent, false)) {

    private lateinit var presenter: ReportPresenter
    private val mName: TextView = itemView.findViewById(R.id.report_name)
    private val mDescription: TextView = itemView.findViewById(R.id.report_description)

    fun bind(presenter: ReportPresenter) {
        this.presenter = presenter
        mName.text = presenter.Name
        mDescription.text = presenter.Description
    }

    init {
        itemView.setOnClickListener { click(presenter) }
        itemView.setOnCreateContextMenuListener { _, _, _ ->
            if (!presenter.ConfigName.isNullOrBlank())
                onContextMenuHandler(presenter)
        }
    }
}
