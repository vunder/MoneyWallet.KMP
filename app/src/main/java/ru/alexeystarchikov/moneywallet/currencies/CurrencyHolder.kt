package ru.alexeystarchikov.moneywallet.currencies

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemCurrencyBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

internal class CurrencyHolder(
    private val binding: ListItemCurrencyBinding,
    contextMenuHandler: (Currency) -> Unit
) : RecyclerView.ViewHolder(binding.root) {
    private lateinit var currency: Currency

    fun bind(currency: Currency, currencyRate: CurrencyRate?) {
        this.currency = currency
        binding.currencyName.text = this.currency.name
        binding.currencyIsocode.text = this.currency.isoCode
        binding.currencyMaincurrency.visibility =
            if (this.currency.isMain) View.VISIBLE else View.GONE
        if (!currency.isMain && currencyRate != null) {
            val format = "%.${max(currency.digits, 1) * 2}f"
            binding.currencyRate.text = String.format(
                Locale.getDefault(),
                format,
                currencyRate.rate
            )
            if (currencyRate.date != null) binding.currencyUpdateDate.text =
                SimpleDateFormat.getDateInstance().format(currencyRate.date!!)
        } else {
            binding.currencyRate.text = null
            binding.currencyUpdateDate.text = null
        }
    }

    init {
        itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuHandler(currency) }
    }
}
