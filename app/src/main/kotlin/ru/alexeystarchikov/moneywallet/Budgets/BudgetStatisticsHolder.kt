package ru.alexeystarchikov.moneywallet.Budgets

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo

class BudgetStatisticsHolder(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_budget_statistics, parent, false)) {
    private val periodTextView: TextView = itemView.findViewById(R.id.period)
    private val amountTextView: TextView = itemView.findViewById(R.id.amount)
    private val differenceTextView: TextView = itemView.findViewById(R.id.amount_diff)

    fun bind(info: PeriodInfo) {
        periodTextView.text = info.Period
        amountTextView.text = info.Amount
        differenceTextView.text = info.AmountDiff
        differenceTextView.setTextColor(ContextCompat.getColor(
                itemView.context,
                if (info.AmountDiff.startsWith("+")) R.color.amountPositive else R.color.amountNegative)
        )
    }

}
