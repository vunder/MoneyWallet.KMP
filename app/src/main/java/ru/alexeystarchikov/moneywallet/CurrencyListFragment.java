package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;

public class CurrencyListFragment extends Fragment {

    private static final String TAG = CurrencyListFragment.class.getName();

    @Inject
    MoneyWalletDatabase database;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    private CurrencyAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_currency_list, container, false);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        updateUI(view);
        view.findViewById(R.id.floatingActionButton).setOnClickListener(v -> {
            Intent intent = CurrencyActivity.newIntent(getContext(), 0);
            startActivity(intent);
        });

        return view;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                Activity activity = getActivity();
                if (activity != null) {
                    activity.onBackPressed();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int position;
        try {
            position = adapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }

        Currency currency = adapter.currencies.get(position);
        if (currency != null) {
            switch (item.getItemId()) {
                case R.id.currency_item_menu_edit:
                    Intent intent = CurrencyActivity.newIntent(getContext(), currency.getId());
                    startActivity(intent);
                    return true;
                case R.id.currency_item_menu_delete:
                    if (getContext() != null) {
                        if (!currency.isMain()) {
                            new AlertDialog.Builder(getContext())
                                    .setTitle(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                    //.setMessage(String.format(getString(R.string.schedule_delete_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                                    .setNegativeButton(R.string.dialog_no, null)
                                    .setPositiveButton(R.string.currency_delete, (dialogInterface, what) -> {
                                        database.getCurrencyDao().removeRates(currency.getId());
                                        database.getCurrencyDao().remove(currency);
                                    })
                                    .show();
                        } else {
                            new AlertDialog.Builder(getContext())
                                    .setTitle(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                    .setMessage(R.string.currency_delete_cannot_delete_main)
                                    .setPositiveButton(R.string.dialog_ok, null)
                                    .show();
                        }
                    }
                    return true;
                case R.id.currency_item_menu_set_as_current:
                    return true;
            }
        }
        return super.onContextItemSelected(item);
    }

    private void updateUI(View view) {
        adapter = new CurrencyAdapter();
        RecyclerView recyclerView = view.findViewById(R.id.currency_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
        database.getCurrencyDao().observeAll().observe(this, currencies -> adapter.setItems(currencies));
    }

    private class CurrencyHolder extends RecyclerView.ViewHolder
            implements View.OnCreateContextMenuListener {

        private TextView nameTextView;
        private TextView isoCodeTextView;
        private TextView isMainCurrencyTextView;
        private TextView rateTextView;
        private TextView dateTextView;
        private Currency currency;

        CurrencyHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_currency, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            nameTextView = itemView.findViewById(R.id.currency_name);
            isoCodeTextView = itemView.findViewById(R.id.currency_isocode);
            isMainCurrencyTextView = itemView.findViewById(R.id.currency_maincurrency);
            rateTextView = itemView.findViewById(R.id.currency_rate);
            dateTextView = itemView.findViewById(R.id.currency_update_date);
        }

        public void bind(Currency currency, CurrencyRate currencyRate) {
            this.currency = currency;
            nameTextView.setText(this.currency.getName());
            isoCodeTextView.setText(this.currency.getISOCode());
            isMainCurrencyTextView.setVisibility(this.currency.isMain() ? View.VISIBLE : View.GONE);
            if (!currency.isMain() && currencyRate != null) {
                String format = "%." + Math.max(currency.getDigits(), 1) * 2 + "f";
                rateTextView.setText(
                        String.format(
                                Locale.getDefault(),
                                format,
                                currencyRate.getRate()
                        )
                );
                dateTextView.setText(SimpleDateFormat.getDateInstance().format(currencyRate.getDate()));
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_currency_item, contextMenu);
//                MenuItem menuItem = contextMenu.findItem(R.id.currency_item_menu_set_as_current);
//                if (menuItem != null) {
//                    menuItem.setVisible(!currency.isMain());
//                }
            }
        }
    }

    private class CurrencyAdapter extends RecyclerView.Adapter<CurrencyHolder> {

        private List<Currency> currencies = new ArrayList<>();
        private  int position;

        CurrencyAdapter() { }

        @Override
        public int getItemCount() {
            return currencies.size();
        }

        @Override
        public void onBindViewHolder(@NonNull CurrencyHolder holder, int position) {
            Currency currency = currencies.get(position);
            CurrencyRate rate = database.getCurrencyDao().getRate(currency.getId());
            holder.bind(currency, rate);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(position);
                return false;
            });
        }

        @NonNull
        @Override
        public CurrencyHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new CurrencyHolder(layoutInflater, parent);
        }
        public int getPosition() {
            return position;
        }

        public void setPosition(int value) {
            position = value;
        }

        void setItems(List<Currency> currencies) {
            this.currencies.clear();
            this.currencies.addAll(currencies);
            notifyDataSetChanged();
        }
    }

}
