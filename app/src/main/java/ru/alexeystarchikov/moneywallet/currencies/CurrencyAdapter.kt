package ru.alexeystarchikov.moneywallet.currencies

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.ListItemCurrencyBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.*

internal class CurrencyAdapter(
    private val database: MoneyWalletDatabase,
    private val contextMenuHandler: (Currency) -> Unit
) : RecyclerView.Adapter<CurrencyHolder>() {
    private var currencies: List<Currency> = ArrayList()

    override fun getItemCount(): Int = currencies.size

    override fun onBindViewHolder(holder: CurrencyHolder, position: Int) {
        val currency = currencies[position]
        val rate = database.currencyRateDao[currency.id]
        holder.bind(currency, rate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CurrencyHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val viewHolder =
            CurrencyHolder(
                ListItemCurrencyBinding.inflate(layoutInflater, parent, false),
                contextMenuHandler
            )
        return viewHolder
    }

    fun setItems(currencies: List<Currency>) {
        val diffResult = DiffUtil.calculateDiff(CurrencyDiffCallback(this.currencies, currencies))
        this.currencies = currencies
        diffResult.dispatchUpdatesTo(this)
    }

    private class CurrencyDiffCallback(
        val oldItems: List<Currency>,
        var newItems: List<Currency>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].id == newItems[newItemPosition].id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition] == newItems[newItemPosition]
    }
}
