package ru.alexeystarchikov.moneywallet.Budgets

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo

class BudgetStatisticsAdapter : RecyclerView.Adapter<BudgetStatisticsHolder>() {
    private var statistics: List<PeriodInfo>? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetStatisticsHolder {
        val inflater = LayoutInflater.from(parent.context)
        return BudgetStatisticsHolder(inflater, parent)
    }

    override fun onBindViewHolder(holder: BudgetStatisticsHolder, position: Int) {
        holder.bind(statistics!![position])
    }

    override fun getItemCount(): Int =
            statistics?.size ?: 0

    fun setItems(value: List<PeriodInfo>?) {
        statistics = value
        notifyDataSetChanged()
    }
}
