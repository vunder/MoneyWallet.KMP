package ru.alexeystarchikov.moneywallet.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardBudgetBinding
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.util.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class BudgetHolder(
    clickHandler: (View, Budget) -> Unit,
    private val mBinding: ListItemDashboardBudgetBinding
) : RecyclerView.ViewHolder(mBinding.root) {
    private lateinit var mBudget: Budget

    fun bind(currency: Currency, budget: Budget) {
        mBudget = budget
        mBinding.budgetName.text = mBudget.name
        mBinding.budgetBalance.text = currency.amountToText(mBudget.balance)
        var progress = 0.0
        val zeroLimit = 10.0.pow(-max(currency.digits, 1) * 2)
        if (mBudget.balance != null && mBudget.limit.abs() > BigDecimal.valueOf(zeroLimit)) {
            val coeff = mBudget.balance!!.divide(mBudget.limit, MathContext.DECIMAL128).abs()
            progress = coeff.multiply(BigDecimal.valueOf(100))
                .toDouble()
            (mBinding.budgetPercentLeft.layoutParams as LinearLayout.LayoutParams).weight = min(coeff.toFloat(), 1f)
            (mBinding.budgetPercentRight.layoutParams as LinearLayout.LayoutParams).weight = max(1f - coeff.toFloat(), 0f)
        }
        mBinding.budgetPercent.text = String.format(Locale.getDefault(), "%.2f%%", progress)
    }

    init {
        itemView.setOnClickListener { clickHandler.invoke(itemView, mBudget) }
    }
}
