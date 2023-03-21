package ru.alexeystarchikov.moneywallet.budgets

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo
import java.math.BigDecimal

class BudgetStatisticsHolder(
    inflater: LayoutInflater,
    parent: ViewGroup?,
    private val currency: Currency
) :
    RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_budget_statistics, parent, false)) {
    private val periodTextView: TextView = itemView.findViewById(R.id.period)
    private val amountTextView: TextView = itemView.findViewById(R.id.amount)
    private val differenceTextView: TextView = itemView.findViewById(R.id.amount_diff)

    fun bind(info: PeriodInfo) {
        periodTextView.text = info.period.ifBlank { itemView.context.getString(R.string.total) }
        amountTextView.text = currency.amountToText(info.amount)
        differenceTextView.text = if (info.amountDiff > BigDecimal.ZERO)
            "+" + currency.amountToText(info.amountDiff)
        else
            currency.amountToText(info.amountDiff)
        differenceTextView.setTextColor(
            ContextCompat.getColor(
                itemView.context,
                if (info.amountDiff > BigDecimal.ZERO) R.color.amountPositive else R.color.amountNegative
            )
        )
    }

}
