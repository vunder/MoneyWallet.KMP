package ru.alexeystarchikov.moneywallet.accounts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionBinding

class AccountProjectionAdapter(
    private val dateFormat: String
) : ListAdapter<ProjectionModel, RecyclerView.ViewHolder>(callback), StickyHeaderHandler {
    companion object {
        val callback = object : DiffUtil.ItemCallback<ProjectionModel>() {
            override fun areItemsTheSame(
                oldItem: ProjectionModel,
                newItem: ProjectionModel
            ): Boolean {
                val isSameData = oldItem is ProjectionModel.ProjectionData
                        && newItem is ProjectionModel.ProjectionData
                        && oldItem.date == newItem.date
                        && oldItem.amount == newItem.amount
                val isSameHeader = oldItem is ProjectionModel.ProjectionHeader
                        && newItem is ProjectionModel.ProjectionHeader
                        && oldItem.amount == newItem.amount
                        && oldItem.balance == newItem.balance
                        && oldItem.date == newItem.date
                return isSameData || isSameHeader
            }

            override fun areContentsTheSame(
                oldItem: ProjectionModel,
                newItem: ProjectionModel
            ) = oldItem == newItem
        }
    }

    override fun getItemViewType(position: Int): Int =
        if (getItem(position) is ProjectionModel.ProjectionData) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
            ProjectionHolder(
                ListItemProjectionBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                ),
                dateFormat
            )


    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        if (item is ProjectionModel.ProjectionData)
            (holder as ProjectionHolder).bind(item)
    }

    override fun getAdapterData(): MutableList<*> = currentList
}
