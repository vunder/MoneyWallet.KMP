package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Context;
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

public class CurrencyAdapter extends ArrayAdapter<CurrencyListService.CurrencyModel> {

    public interface ToStringOperation {
        String toString(CurrencyListService.CurrencyModel currency);
    }

    private List<CurrencyListService.CurrencyModel> mItems;
    private int mResourceId;
    private ToStringOperation mToStringOperation;

    CurrencyAdapter(@NonNull Context context, int resource,
                    @NonNull List<CurrencyListService.CurrencyModel> objects,
                    @NonNull ToStringOperation toString) {
        super(context, resource, objects);
        mItems = new ArrayList<>(objects);
        mResourceId = resource;
        mToStringOperation = toString;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            LayoutInflater inflater = ((Activity) getContext()).getLayoutInflater();
            view = inflater.inflate(mResourceId, parent, false);
            CurrencyListService.CurrencyModel currency = mItems.get(position);
            TextView name = view.findViewById(R.id.currency_name);
            if (name != null) {
                name.setText(currency.Name);
            }
            TextView isoCode = view.findViewById(R.id.currency_iso_code);
            if (isoCode != null) {
                isoCode.setText(currency.Code);
            }
            TextView suffix = view.findViewById(R.id.currency_suffix);
            if (suffix != null) {
                suffix.setText(currency.Suffix);
            }
        }
        return view;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return mFilter;
    }

    private Filter mFilter = new Filter() {
        List<CurrencyListService.CurrencyModel> mSuggestions = new ArrayList<>();

        @Override
        public CharSequence convertResultToString(Object resultValue) {
            return mToStringOperation.toString((CurrencyListService.CurrencyModel) resultValue);
        }

        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            if (!StringUtils.isEmpty(constraint)) {
                String pattern = constraint.toString().toLowerCase();
                mSuggestions.clear();
                for (CurrencyListService.CurrencyModel currency : mItems) {
                    if (currency.Name.toLowerCase().contains(pattern) || currency.Code.toLowerCase().contains(pattern)) {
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
                clear();
                for (CurrencyListService.CurrencyModel currency: tempValues) {
                    add(currency);
                }
                notifyDataSetChanged();
            } else {
                clear();
                notifyDataSetChanged();
            }
        }
    };
}
