package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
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

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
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
        List<Currency> currencies = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .getAllCurrencies();
        mAdapter = new CurrencyAdapter(currencies);
        mCurrencyRecyclerView.setAdapter(mAdapter);
    }

    private class CurrencyHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private TextView mIsMainCurrencyTextView;
        private Currency mCurrency;

        public CurrencyHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_currency, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
            mIsMainCurrencyTextView = (TextView)itemView.findViewById(R.id.currency_maincurrency);
        }

        public void bind(Currency currency) {
            mCurrency = currency;
            mNameTextView.setText(mCurrency.getName());
            mISOCodeTextView.setText(mCurrency.getISOCode());
            mIsMainCurrencyTextView.setVisibility(mCurrency.isMain() ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onClick(View view) {
            Intent intent = CurrencyActivity.newIntent(getActivity(), mCurrency.getId());
            startActivity(intent);
        }
    }

    private class CurrencyAdapter extends RecyclerView.Adapter<CurrencyHolder> {

        private List<Currency> mCurrencies;

        public CurrencyAdapter(List<Currency> currencies) {
            mCurrencies = currencies;
        }

        @Override
        public int getItemCount() {
            return mCurrencies.size();
        }

        @Override
        public void onBindViewHolder(CurrencyHolder holder, int position) {
            Currency currency = mCurrencies.get(position);
            holder.bind(currency);
        }

        @Override
        public CurrencyHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new CurrencyHolder(layoutInflater, parent);
        }
    }

}
