package ru.alexeystarchikov.moneywallet.budgets

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.min

internal class BudgetHolder(
    inflater: LayoutInflater,
    parent: ViewGroup?,
    private val dayMonthFormat: String,
    contextMenuHandler: (Budget) -> Unit
) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_budget, parent, false)) {
    private val mNameTextView: TextView = itemView.findViewById(R.id.budget_name)
    private val mPeriodTextView: TextView = itemView.findViewById(R.id.budget_period)
    private val mLimitTextView: TextView = itemView.findViewById(R.id.budget_limit)
    private val mBalanceTextView: TextView = itemView.findViewById(R.id.budget_balance)
    private val mPercentTextView: TextView = itemView.findViewById(R.id.budget_percent)
    private val mProgressBar: ProgressBar = itemView.findViewById(R.id.budget_progress)
    private lateinit var mBudget: Budget

    fun bind(budget: Budget, currency: Currency?) {
        mBudget = budget
        mNameTextView.text = mBudget.name
        mLimitTextView.text = currency!!.amountToText(mBudget.limit)
        mBalanceTextView.text = currency.amountToText(mBudget.balance)
        var progress = 0.0
        if (mBudget.balance != null && mBudget.limit.compareTo(BigDecimal.ZERO) != 0) {
            progress = mBudget.balance!!
                .divide(mBudget.limit, MathContext.DECIMAL128)
                .multiply(BigDecimal.valueOf(100))
                .abs()
                .toDouble()
        }
        mProgressBar.progress = min(progress, 100.0).toInt()
        mPercentTextView.text = String.format(Locale.getDefault(), "%.2f%%", progress)
        val helper = BudgetTypeHelper(mBudget.type, mBudget.startDate, mBudget.endDate)
        val dateFormat = when (mBudget.type) {
            BudgetType.Weekly -> {
                SimpleDateFormat("E", Locale.getDefault())
            }
            BudgetType.Monthly -> {
                SimpleDateFormat(dayMonthFormat, Locale.getDefault())
            }
            BudgetType.Yearly -> {
                SimpleDateFormat("MMM", Locale.getDefault())
            }
        }
        val text =
            "${dateFormat.format(helper.dateStart)} - ${dateFormat.format(helper.budgetDateEnd)}"
        mPeriodTextView.text = text
    }

    init {
        itemView.setOnClickListener {
            val intent = BudgetDetailsActivity.newIntent(itemView.context, mBudget.id)
            itemView.context.startActivity(intent)
        }
        itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuHandler(mBudget) }
    }
}
