package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Context;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Services.CurrencyListService;

import static androidx.core.content.ContextCompat.getColor;

public class CurrencyAdapter extends ArrayAdapter<CurrencyListService.CurrencyModel> {

    public interface ToStringOperation {
        String toString(CurrencyListService.CurrencyModel currency);
    }

    private List<CurrencyListService.CurrencyModel> mItems, mTempItems, mSuggestions;
    private int mResourceId;
    private ToStringOperation mToStringOperation;
    private String mTemplate = "";
    private int mColorSpan;

    CurrencyAdapter(@NonNull Context context, int resource,
                    @NonNull List<CurrencyListService.CurrencyModel> objects,
                    @NonNull ToStringOperation toString) {
        super(context, resource, objects);
        mItems = objects;
        mResourceId = resource;
        mToStringOperation = toString;
        mTempItems = new ArrayList<>(mItems);
        mSuggestions = new ArrayList<>();
        mColorSpan = getColor(context, R.color.colorAccent);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            LayoutInflater inflater = ((Activity) getContext()).getLayoutInflater();
            view = inflater.inflate(mResourceId, parent, false);
        }
        CurrencyListService.CurrencyModel currency = getItem(position);
        if (currency != null) {
            TextView name = view.findViewById(R.id.currency_name);
            Spannable span = new SpannableString(currency.getName());
            highlightSpan(span, currency.getName(), mTemplate, mColorSpan);
            name.setText(span);

            TextView isoCode = view.findViewById(R.id.currency_iso_code);
            span = new SpannableString(currency.getCode());
            highlightSpan(span, currency.getCode(), mTemplate, mColorSpan);
            isoCode.setText(span);

            TextView suffix = view.findViewById(R.id.currency_suffix);
            suffix.setText(currency.getSuffix());
        }
        return view;
    }

    @Nullable
    @Override
    public CurrencyListService.CurrencyModel getItem(int position) {
        return mItems.get(position);
    }

    @Override
    public int getCount() {
        return mItems.size();
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return mFilter;
    }

    private Filter mFilter = new Filter() {
        @Override
        public CharSequence convertResultToString(Object resultValue) {
            return mToStringOperation.toString((CurrencyListService.CurrencyModel) resultValue);
        }

        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            mTemplate = constraint.toString().toLowerCase();
            if (!StringUtils.isEmpty(constraint)) {
                String pattern = constraint.toString().toLowerCase();
                mSuggestions.clear();
                for (CurrencyListService.CurrencyModel currency : mTempItems) {
                    if (currency.getName().toLowerCase().contains(pattern) || currency.getCode().toLowerCase().contains(pattern)) {
                        mSuggestions.add(currency);
                    }
                }
                FilterResults filterResults = new FilterResults();
                filterResults.values = mSuggestions;
                filterResults.count = mSuggestions.size();
                return filterResults;
            } else {
                return new FilterResults();
            }
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            ArrayList<CurrencyListService.CurrencyModel> tempValues = (ArrayList<CurrencyListService.CurrencyModel>) results.values;
            if (results.count > 0) {
                mItems = tempValues;
                notifyDataSetChanged();
            } else {
                clear();
                notifyDataSetInvalidated();
            }
        }
    };

    private void highlightSpan(Spannable span, String text, String template, int color) {
        if (!StringUtils.isEmpty(template)) {
            int fromIndex = 0;
            text = text.toLowerCase();
            template = template.toLowerCase();
            int start;
            do {
                start = text.indexOf(template, fromIndex);
                if (start >= 0) {
                    span.setSpan(new ForegroundColorSpan(color), start, Math.min(start + template.length(), text.length()), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    fromIndex = start + template.length() + 1;
                }
            } while (start >= 0 && fromIndex > 0 && fromIndex < text.length());
        }
    }
}
