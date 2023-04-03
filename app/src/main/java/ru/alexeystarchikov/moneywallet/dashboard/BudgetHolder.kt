package ru.alexeystarchikov.moneywallet.dashboard

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardBudgetBinding
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency

class BudgetHolder(
    clickHandler: (View, Budget) -> Unit,
    private val mBinding: ListItemDashboardBudgetBinding
) : RecyclerView.ViewHolder(mBinding.root) {
    private lateinit var mBudget: Budget

    fun bind(currency: Currency, budget: Budget) {
        mBudget = budget
    }

    init {
        itemView.setOnClickListener { clickHandler.invoke(itemView, mBudget) }
    }
}
