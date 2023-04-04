package ru.alexeystarchikov.moneywallet.budgets

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency

internal class BudgetAdapter(
    private val mCurrency: Currency,
    private val dateFormat: String,
    private val clickHandler: (View, Budget) -> Unit,
    private val contextMenuHandler: ((Budget) -> Unit)? = null
) : RecyclerView.Adapter<BudgetHolder>() {
    private var mBudgets = emptyList<Budget>()

    override fun getItemCount(): Int = mBudgets.size

    override fun onBindViewHolder(holder: BudgetHolder, position: Int) {
        val budget = mBudgets[position]
        holder.bind(budget, mCurrency)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        return BudgetHolder(layoutInflater, parent, dateFormat, clickHandler, contextMenuHandler)
    }

    fun setData(budgets: List<Budget>) {
        val diffResult = DiffUtil.calculateDiff(BudgetDiffCallback(mBudgets, budgets))
        mBudgets = budgets.toList()
        diffResult.dispatchUpdatesTo(this)
    }

    private class BudgetDiffCallback(
        val oldItems: List<Budget>,
        var newItems: List<Budget>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldItems.size

        override fun getNewListSize(): Int = newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].id == newItems[newItemPosition].id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition]
            val newItem = newItems[newItemPosition]
            return oldItem.name == newItem.name
                    && oldItem.type == newItem.type
                    && oldItem.limit == newItem.limit
                    && oldItem.balance == newItem.balance
                    && oldItem.balance == newItem.balance
                    && oldItem.lastUpdate == newItem.lastUpdate
                    && oldItem.startDate == newItem.startDate
                    && oldItem.endDate == newItem.endDate
        }
    }
}
