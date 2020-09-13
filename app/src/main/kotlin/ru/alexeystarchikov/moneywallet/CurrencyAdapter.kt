package ru.alexeystarchikov.moneywallet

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
import ru.alexeystarchikov.moneywallet.Services.CurrencyListService.CurrencyModel
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import java.util.*

class CurrencyAdapter internal constructor(context: Context, private val mResourceId: Int,
                                           private var mItems: List<CurrencyModel>,
                                           private val mToStringOperation: ToStringOperation) : ArrayAdapter<CurrencyModel?>(context, mResourceId, mItems) {
    interface ToStringOperation {
        fun toString(currency: CurrencyModel): String
    }

    private val mTempItems: List<CurrencyModel> = ArrayList(mItems)
    private val mSuggestions: MutableList<CurrencyModel> = ArrayList()
    private var mTemplate = ""
    private val mColorSpan: Int = ContextCompat.getColor(context, R.color.colorAccent)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        var view = convertView
        if (view == null) {
            val inflater = (context as Activity).layoutInflater
            view = inflater.inflate(mResourceId, parent, false)
        }
        val currency = getItem(position)
        if (currency != null) {
            val name = view!!.findViewById<TextView>(R.id.currency_name)
            var span: Spannable = SpannableString(currency.name)
            highlightSpan(span, currency.name, mTemplate, mColorSpan)
            name.text = span
            val isoCode = view.findViewById<TextView>(R.id.currency_iso_code)
            span = SpannableString(currency.code)
            highlightSpan(span, currency.code, mTemplate, mColorSpan)
            isoCode.text = span
            val suffix = view.findViewById<TextView>(R.id.currency_suffix)
            suffix.text = currency.suffix
        }
        return view!!
    }

    override fun getItem(position: Int): CurrencyModel? {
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
            return mToStringOperation.toString(resultValue as CurrencyModel)
        }

        override fun performFiltering(constraint: CharSequence): FilterResults {
            mTemplate = constraint.toString().toLowerCase(Locale.getDefault())
            return if (!isEmpty(constraint)) {
                val pattern = constraint.toString().toLowerCase(Locale.getDefault())
                mSuggestions.clear()
                for (currency in mTempItems) {
                    if (currency.name!!.toLowerCase(Locale.getDefault()).contains(pattern) || currency.code!!.toLowerCase(Locale.getDefault()).contains(pattern)) {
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
            val tempValues = results?.values as? ArrayList<CurrencyModel>
            if ((results?.count ?: 0) > 0) {
                mItems = tempValues!!
                notifyDataSetChanged()
            } else {
                clear()
                notifyDataSetInvalidated()
            }
        }
    }

    private fun highlightSpan(span: Spannable, text: String?, template: String, color: Int) {
        if (!isEmpty(template)) {
            var fromIndex = 0
            val normalizedText = text!!.toLowerCase(Locale.getDefault())
            val normalizedTemplate = template.toLowerCase(Locale.getDefault())
            var start: Int
            do {
                start = normalizedText.indexOf(normalizedTemplate, fromIndex)
                if (start >= 0) {
                    span.setSpan(ForegroundColorSpan(color), start, Math.min(start + normalizedTemplate.length, normalizedText.length), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    fromIndex = start + normalizedTemplate.length + 1
                }
            } while (start >= 0 && fromIndex > 0 && fromIndex < normalizedText.length)
        }
    }
}