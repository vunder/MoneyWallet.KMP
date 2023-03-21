package ru.alexeystarchikov.moneywallet.budgets

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo

class BudgetStatisticsAdapter(private val currency: Currency) :
    RecyclerView.Adapter<BudgetStatisticsHolder>() {
    private var statistics = ArrayList<PeriodInfo>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetStatisticsHolder {
        val inflater = LayoutInflater.from(parent.context)
        return BudgetStatisticsHolder(inflater, parent, currency)
    }

    override fun onBindViewHolder(holder: BudgetStatisticsHolder, position: Int) {
        holder.bind(statistics[position])
    }

    override fun getItemCount(): Int =
        statistics.size

    fun setItems(value: List<PeriodInfo>) {
        statistics.clear()
        statistics.addAll(value)
        notifyDataSetChanged()
    }
}
