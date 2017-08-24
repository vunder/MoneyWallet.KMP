package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyList;

/**
 * Created by alexe on 23.08.2017.
 */

public class CurrencyListFragment extends Fragment {

    private RecyclerView mCurrencyRecyclerView;
    private CurrencyAdapter mAdapter;

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_currency_list, container, false);
        mCurrencyRecyclerView = (RecyclerView)view.findViewById(R.id.currency_recycler_view);
        mCurrencyRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        updateUI();

        return view;
    }

    private void updateUI() {
        CurrencyList currencyList = CurrencyList.get(getActivity());
        List<Currency> currencies = currencyList.getItems();
        mAdapter = new CurrencyAdapter(currencies);
        mCurrencyRecyclerView.setAdapter(mAdapter);
    }

    private class CurrencyHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private Currency mCurrency;

        public CurrencyHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_currency, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
        }

        public void bind(Currency currency) {
            mCurrency = currency;
            mNameTextView.setText(mCurrency.getName());
            mISOCodeTextView.setText(mCurrency.getISOCode());
        }

        @Override
        public void onClick(View view) {
            Toast.makeText(getActivity(),
                    mCurrency.getName() + " clicked!", Toast.LENGTH_SHORT)
                    .show();
        }
    }


    private class MainCurrencyHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private Currency mCurrency;

        public MainCurrencyHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_currency_main, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
        }

        public void bind(Currency currency) {
            mCurrency = currency;
            mNameTextView.setText(mCurrency.getName());
            mISOCodeTextView.setText(mCurrency.getISOCode());
        }

        @Override
        public void onClick(View view) {
            Toast.makeText(getActivity(), "Main currency clicked!", Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private class CurrencyAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private List<Currency> mCurrencies;

        public CurrencyAdapter(List<Currency> currencies) {
            mCurrencies = currencies;
        }

        @Override
        public int getItemCount() {
            return mCurrencies.size();
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            Currency currency = mCurrencies.get(position);
            if (currency.isMain())
                ((MainCurrencyHolder)holder).bind(currency);
            else
                ((CurrencyHolder)holder).bind(currency);
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            if (viewType == 1)
                return new MainCurrencyHolder(layoutInflater, parent);
            return new CurrencyHolder(layoutInflater, parent);
        }

        @Override
        public int getItemViewType(int position) {
            return mCurrencies.get(position).isMain() ? 1 : 0;
        }
    }
}
