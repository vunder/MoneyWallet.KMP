package ru.alexeystarchikov.moneywallet.recyclerView.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal

class TilesAdapter : ListAdapter<TilesAdapter.TileData, TileHolder>(callback) {
    companion object {
        val callback = object : DiffUtil.ItemCallback<TileData>() {
            override fun areItemsTheSame(oldItem: TileData, newItem: TileData) =
                oldItem.type == newItem.type

            override fun areContentsTheSame(oldItem: TileData, newItem: TileData) =
                oldItem.title == newItem.title
                        && oldItem.oldValue == newItem.oldValue
                        && oldItem.newValue == newItem.newValue
                        && oldItem.currency.id == newItem.currency.id
                        && oldItem.currency.isPrefix == newItem.currency.isPrefix
                        && oldItem.currency.suffix == newItem.currency.suffix
                        && oldItem.currency.digits == newItem.currency.digits
        }
    }

    data class TileData(
        val type: TileType,
        val title: String,
        val oldValue: BigDecimal,
        val newValue: BigDecimal,
        val currency: Currency
    )

    private lateinit var mCurrency: Currency

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileHolder {
        val inflater = LayoutInflater.from(parent.context)
        val reviewType = when (TileType.values()[viewType]) {
            TileType.DailyIncome -> ReviewType.DayIncome
            TileType.DailyExpense -> ReviewType.DayExpense
            TileType.WeeklyIncome -> ReviewType.WeekIncome
            TileType.WeeklyExpense -> ReviewType.WeekExpense
            TileType.MonthlyIncome -> ReviewType.MonthIncome
            TileType.MonthlyExpense -> ReviewType.MonthExpense
            TileType.TotalBalance -> ReviewType.Total
        }
        val holder = when (TileType.values()[viewType]) {
            TileType.DailyIncome, TileType.WeeklyIncome, TileType.MonthlyIncome -> TileHolder(
                inflater.inflate(R.layout.tile_income, parent, false)
            )
            TileType.DailyExpense, TileType.WeeklyExpense, TileType.MonthlyExpense -> TileHolder(
                inflater.inflate(R.layout.tile_expense, parent, false)
            )
            TileType.TotalBalance -> TileHolder(
                inflater.inflate(R.layout.tile_total_balance, parent, false)
            )
            else -> throw NotImplementedError("unknown tile type $viewType")
        }
        holder.itemView.setOnClickListener {
            val intent = TransactionListActivity.newIntent(it.context, reviewType)
            it.context.startActivity(intent)
        }

        return holder
    }

    override fun onBindViewHolder(holder: TileHolder, position: Int) {
        val data = currentList[position]
        holder.bind(data.title, data.oldValue, data.newValue, data.currency)
    }

    override fun getItemViewType(position: Int): Int = currentList[position].type.ordinal

    fun setData(
        titles: Map<TileType, String>,
        values: Map<TileType, Pair<BigDecimal, BigDecimal>>,
        currency: Currency
    ) {
        mCurrency = currency
        val list = TileType.values().map {
            TileData(it, titles[it] ?: "", values[it]!!.first, values[it]!!.second, currency)
        }

        submitList(list)
    }

    init {
        this.submitList(emptyList())
    }
}
