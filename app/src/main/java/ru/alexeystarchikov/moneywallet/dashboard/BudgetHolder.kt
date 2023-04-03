package ru.alexeystarchikov.moneywallet.dashboard

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardBudgetBinding
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.util.*
import kotlin.math.min

class BudgetHolder(
    clickHandler: (View, Budget) -> Unit,
    private val mBinding: ListItemDashboardBudgetBinding
) : RecyclerView.ViewHolder(mBinding.root) {
    private lateinit var mBudget: Budget

    fun bind(currency: Currency, budget: Budget) {
        mBudget = budget
        mBinding.budgetName.text = mBudget.name
        mBinding.budgetLimit.text = currency.amountToText(mBudget.limit)
        mBinding.budgetBalance.text = currency.amountToText(mBudget.balance)
        var progress = 0.0
        if (mBudget.balance != null && mBudget.limit.compareTo(BigDecimal.ZERO) != 0) {
            progress = mBudget.balance!!
                .divide(mBudget.limit, MathContext.DECIMAL128)
                .multiply(BigDecimal.valueOf(100))
                .abs()
                .toDouble()
        }
        mBinding.budgetProgress.progress = min(progress, 100.0).toInt()
        mBinding.budgetPercent.text = String.format(Locale.getDefault(), "%.2f%%", progress)
    }

    init {
        itemView.setOnClickListener { clickHandler.invoke(itemView, mBudget) }
    }
}
