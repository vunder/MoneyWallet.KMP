package ru.alexeystarchikov.moneywallet.recyclerView.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal
import java.util.*

class TilesAdapter : RecyclerView.Adapter<TileHolder>() {
    private val mTiles: MutableList<TileType> = mutableListOf()
    private val mTitles: MutableMap<TileType, String> = EnumMap(TileType::class.java)
    private val mValues: MutableMap<TileType, Pair<BigDecimal, BigDecimal>> = EnumMap(TileType::class.java)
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
        val tileType = TileType.values()[position]
        holder.bind(mTitles[tileType] ?: "", mValues[tileType]!!.first, mValues[tileType]!!.second, mCurrency)
    }

    override fun getItemViewType(position: Int): Int = mTiles[position].ordinal

    override fun getItemCount(): Int = mTiles.size

    fun setData(titles: Map<TileType, String>, values: Map<TileType, Pair<BigDecimal, BigDecimal>>, currency: Currency) {
        mTiles.clear()
        mTiles.addAll(TileType.values())
        mCurrency = currency
        mTitles.clear()
        mTitles.putAll(titles)
        mValues.clear()
        mValues.putAll(values)

        notifyDataSetChanged()
    }
}
