package ru.alexeystarchikov.moneywallet.dashboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardBudgetBinding
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency

class DashboardBudgetsAdapter(
    private val mCurrency: Currency,
    private val mClickHandler: (View, Budget) -> Unit
) : ListAdapter<Budget, BudgetHolder>(callback) {
    companion object {
        val callback = object : DiffUtil.ItemCallback<Budget>() {
            override fun areItemsTheSame(
                oldItem: Budget,
                newItem: Budget
            ) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: Budget,
                newItem: Budget
            ) = oldItem.name == newItem.name
                    && oldItem.type == newItem.type
                    && oldItem.limit == newItem.limit
                    && oldItem.balance == newItem.balance
                    && oldItem.balance == newItem.balance
                    && oldItem.lastUpdate == newItem.lastUpdate
                    && oldItem.startDate == newItem.startDate
                    && oldItem.endDate == newItem.endDate
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetHolder {
        val inflater = LayoutInflater.from(parent.context)
        return BudgetHolder(
            mClickHandler,
            ListItemDashboardBudgetBinding.inflate(inflater, parent, false)
        )
    }

    override fun onBindViewHolder(holder: BudgetHolder, position: Int) =
        holder.bind(mCurrency, getItem(position))
}
