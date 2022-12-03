package ru.alexeystarchikov.moneywallet.recyclerView.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.util.*

class TilesAdapter : RecyclerView.Adapter<TileHolder>() {
    private val mTiles: Array<TileType> = TileType.values()
    private val mTitles: MutableMap<TileType, String> = EnumMap(TileType::class.java)
    private val mValues: MutableMap<TileType, String> = EnumMap(TileType::class.java)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileHolder {
        val inflater = LayoutInflater.from(parent.context)
        val holder = when (TileType.values()[viewType]) {
            TileType.DailyIncome -> TileHolder(
                inflater.inflate(
                    R.layout.tile_daily_income,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.DayIncome)
                    it.context.startActivity(intent)
                }
            }
            TileType.DailyExpense -> TileHolder(
                inflater.inflate(
                    R.layout.tile_daily_expense,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.DayExpense)
                    it.context.startActivity(intent)
                }
            }
            TileType.WeeklyIncome -> TileHolder(
                inflater.inflate(
                    R.layout.tile_weekly_income,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.WeekIncome)
                    it.context.startActivity(intent)
                }
            }
            TileType.WeeklyExpense -> TileHolder(
                inflater.inflate(
                    R.layout.tile_weekly_expense,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.WeekExpense)
                    it.context.startActivity(intent)
                }
            }
            TileType.MonthlyIncome -> TileHolder(
                inflater.inflate(
                    R.layout.tile_monthly_income,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.MonthIncome)
                    it.context.startActivity(intent)
                }
            }
            TileType.MonthlyExpense -> TileHolder(
                inflater.inflate(
                    R.layout.tile_monthly_expense,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.MonthExpense)
                    it.context.startActivity(intent)
                }
            }
            TileType.TotalBalance -> TileHolder(
                inflater.inflate(
                    R.layout.tile_total_balance,
                    parent,
                    false
                )
            ).apply {
                itemView.setOnClickListener {
                    val intent = TransactionListActivity.newIntent(it.context, ReviewType.Total)
                    it.context.startActivity(intent)
                }
            }
            else -> throw NotImplementedError("unknown tile type $viewType")
        }

        return holder
    }

    override fun onBindViewHolder(holder: TileHolder, position: Int) {
        val tileType = TileType.values()[position]
        holder.bind(mTitles[tileType] ?: "", mValues[tileType] ?: "")
    }

    override fun getItemViewType(position: Int): Int = mTiles[position].ordinal

    override fun getItemCount(): Int = mTiles.size

    fun setData(titles: Map<TileType, String>, values: Map<TileType, String>) {
        mTitles.clear()
        mTitles.putAll(titles)
        mValues.clear()
        mValues.putAll(values)
        notifyDataSetChanged()
    }
}
