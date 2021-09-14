package ru.alexeystarchikov.moneywallet.currencies

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.databinding.ListItemCurrencyBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.*
import kotlin.math.pow
import kotlin.math.roundToInt

internal class CurrencyAdapter(
    private val contextMenuHandler: (Currency) -> Unit
) : RecyclerView.Adapter<CurrencyHolder>() {
    private var currencies: List<CurrencyWithRate> = ArrayList()

    override fun getItemCount(): Int = currencies.size

    override fun onBindViewHolder(holder: CurrencyHolder, position: Int) {
        val item = currencies[position]
        holder.bind(item.currency, item.rate)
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

    fun setItems(currencies: List<CurrencyWithRate>) {
        val diffResult = DiffUtil.calculateDiff(CurrencyDiffCallback(this.currencies, currencies))
        this.currencies = currencies.toList()
        diffResult.dispatchUpdatesTo(this)
    }

    private class CurrencyDiffCallback(
        val oldItems: List<CurrencyWithRate>,
        var newItems: List<CurrencyWithRate>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldItems.size

        override fun getNewListSize(): Int = newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].currency.id == newItems[newItemPosition].currency.id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition].currency
            val newItem = newItems[newItemPosition].currency
            return oldItem.name == newItem.name
                    && oldItem.isoCode == newItem.isoCode
                    && oldItem.suffix == newItem.suffix
                    && oldItem.isPrefix == newItem.isPrefix
                    && oldItem.digits == newItem.digits
                    && oldItem.isMain == newItem.isMain
                    && oldItems[oldItemPosition].rate?.date == newItems[newItemPosition].rate?.date
                    && oldItems[oldItemPosition].rateValue.pow(10 * oldItem.digits)
                .roundToInt() == newItems[newItemPosition].rateValue.pow(10 * newItem.digits)
                .roundToInt()
        }
    }
}
