package ru.alexeystarchikov.moneywallet.currencies

import android.app.Activity
import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Filter
import android.widget.TextView
import androidx.core.content.ContextCompat
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfo
import java.util.*
import kotlin.math.min

class CurrencyArrayAdapter internal constructor(
    context: Context,
    private val mResourceId: Int,
    private var mItems: List<CurrencyInfo>,
    private val mToStringOperation: ((currency: CurrencyInfo) -> String)
) : ArrayAdapter<CurrencyInfo?>(context, mResourceId, mItems) {

    private val mTempItems: List<CurrencyInfo> = ArrayList(mItems)
    private val mSuggestions: MutableList<CurrencyInfo> = ArrayList()
    private var mTemplate = ""
    private val mColorSpan: Int = ContextCompat.getColor(context, R.color.colorAccent)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: run {
            val inflater = (context as Activity).layoutInflater
            return@run inflater.inflate(mResourceId, parent, false)
        }
        val currency = getItem(position)
        val name = view.findViewById<TextView>(R.id.currency_name)
        var span: Spannable = SpannableString(currency.name)
        highlightSpan(span, currency.name, mTemplate, mColorSpan)
        name.text = span
        val isoCode = view.findViewById<TextView>(R.id.currency_iso_code)
        span = SpannableString(currency.code)
        highlightSpan(span, currency.code, mTemplate, mColorSpan)
        isoCode.text = span
        val suffix = view.findViewById<TextView>(R.id.currency_suffix)
        suffix.text = currency.suffix
        return view
    }

    override fun getItem(position: Int): CurrencyInfo {
        return mItems[position]
    }

    override fun getCount(): Int {
        return mItems.size
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getFilter(): Filter {
        return mFilter
    }

    private val mFilter: Filter = object : Filter() {
        override fun convertResultToString(resultValue: Any): CharSequence {
            return mToStringOperation.invoke(resultValue as CurrencyInfo)
        }

        override fun performFiltering(constraint: CharSequence): FilterResults {
            mTemplate = constraint.toString().lowercase(Locale.getDefault())
            return if (constraint.isNotBlank()) {
                val pattern = constraint.toString().lowercase(Locale.getDefault())
                mSuggestions.clear()
                for (currency in mTempItems) {
                    if (currency.name.lowercase(Locale.getDefault())
                            .contains(pattern) || currency.code.lowercase(Locale.getDefault())
                            .contains(pattern)
                    ) {
                        mSuggestions.add(currency)
                    }
                }
                val filterResults = FilterResults()
                filterResults.values = mSuggestions
                filterResults.count = mSuggestions.size
                filterResults
            } else {
                FilterResults()
            }
        }

        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            val tempValues = results?.values as? ArrayList<*>
            if ((results?.count ?: 0) > 0) {
                mItems = tempValues?.map { it as CurrencyInfo } ?: emptyList()
                notifyDataSetChanged()
            } else {
                mItems = emptyList()
                notifyDataSetInvalidated()
            }
        }
    }

    private fun highlightSpan(span: Spannable, text: String?, template: String, color: Int) {
        if (template.isNotBlank()) {
            var fromIndex = 0
            val normalizedText = text!!.lowercase(Locale.getDefault())
            val normalizedTemplate = template.lowercase(Locale.getDefault())
            var start: Int
            do {
                start = normalizedText.indexOf(normalizedTemplate, fromIndex)
                if (start >= 0) {
                    span.setSpan(
                        ForegroundColorSpan(color),
                        start,
                        min(start + normalizedTemplate.length, normalizedText.length),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    fromIndex = start + normalizedTemplate.length + 1
                }
            } while (start >= 0 && fromIndex > 0 && fromIndex < normalizedText.length)
        }
    }
}
