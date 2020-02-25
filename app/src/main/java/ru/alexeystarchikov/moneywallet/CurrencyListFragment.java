package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.util.Log;
import android.text.TextUtils;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.Services.CurrencyListService;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class CurrencyListFragment extends Fragment {

    private static final String TAG = CurrencyListFragment.class.getName();

    @Inject
    MoneyWalletDatabase mDatabase;
    private CurrencyAdapter mAdapter;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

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
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);

        inflater.inflate(R.menu.menu_currency_list, menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (getContext() == null)
            return super.onOptionsItemSelected(item);

        switch (item.getItemId()) {
            case R.id.menu_currencies_refresh_rates:
                mDatabase.getCurrencyDao().observeAll().observe(this, list -> {
                    final Currency main = mDatabase.getCurrencyDao().getMainCurrency();
                    final Calendar today = Calendar.getInstance(Locale.getDefault());
                    DateTimeUtils.resetTime(today);
                    mCompositeDisposable.add(Observable.fromArray(list.toArray(new Currency[]{}))
                            .filter(x -> !x.isMain())
                            .filter(x -> {
                                CurrencyRate currencyRate = mDatabase.getCurrencyRateDao().getLatestCurrencyRate(x.getId());
                                Calendar calendar = Calendar.getInstance(Locale.getDefault());
                                calendar.setTime(currencyRate.getDate());
                                return calendar.compareTo(today) < 0;
                            })
                            .map(Currency::getISOCode)
                            .flatMap(x -> new CurrencyListService().getRate(x, main.getISOCode()).toObservable().doOnError(e -> {}))
                            .filter(x -> x != null)
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribe(
                                    rateInfo -> {
                                        for (Currency currency : list) {
                                            if (currency.getISOCode().equals(rateInfo.Code)) {
                                                mDatabase.getCurrencyRateDao().add(new CurrencyRate(
                                                        rateInfo.UpdateTime,
                                                        rateInfo.Rate,
                                                        currency
                                                ));
                                                break;
                                            }
                                        }
                                    },
                                    error -> {
                                        Log.e(this.getClass().getSimpleName(), "Update all currencies", error);
                                        Toast.makeText(getContext(), "Error while updating currencies rates", Toast.LENGTH_LONG).show();
                                    },
                                    () -> mCompositeDisposable.add(Observable.just(1)
                                            .observeOn(AndroidSchedulers.mainThread())
                                            .subscribe(
                                                    (i) -> {
                                                    },
                                                    error -> {
                                                    },
                                                    () -> mAdapter.notifyDataSetChanged()
                                            ))
                            ));
                });
                return true;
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
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }

        Currency currency = mAdapter.currencies.get(position);
        if (currency != null) {
            switch (item.getItemId()) {
                case R.id.currency_item_menu_edit:
                    Intent intent = CurrencyActivity.newIntent(getContext(), currency.getId());
                    startActivity(intent);
                    return true;
                case R.id.currency_item_menu_delete:
                    if (getContext() == null) {
                        return true;
                    }
                    if (!currency.isMain()) {
                        //Cannot delete currency in case it present in accounts
                        List<Account> accounts = mDatabase.getAccountDao().getAccountsWithCurrency(currency.getId());
                        if (!accounts.isEmpty()) {
                            List<String> names = new ArrayList<>();
                            for (Account account : accounts) {
                                names.add(account.getName());
                            }
                            String accountNames = TextUtils.join(", ", names);
                            new AlertDialog.Builder(getContext())
                                    .setTitle(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                    .setMessage(String.format(getString(R.string.currency_delete_cannot_delete_because_accounts), accountNames))
                                    .setPositiveButton(R.string.dialog_ok, null)
                                    .show();
                        } else {
                            new AlertDialog.Builder(getContext())
                                    .setTitle(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                    .setMessage(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                    .setNegativeButton(R.string.dialog_no, null)
                                    .setPositiveButton(R.string.currency_delete, (dialogInterface, what) -> {
                                        mDatabase.getCurrencyDao().removeRates(currency.getId());
                                        mDatabase.getCurrencyDao().remove(currency);
                                        //Clearing "Review" data
                                        PreferencesHelper.resetReview(this);
                                    })
                                    .show();
                        }
                    } else {
                        new AlertDialog.Builder(getContext())
                                .setTitle(String.format(getString(R.string.currency_delete_title), currency.getName(), currency.getISOCode()))
                                .setMessage(R.string.currency_delete_cannot_delete_main)
                                .setPositiveButton(R.string.dialog_ok, null)
                                .show();
                    }
                    return true;
                case R.id.currency_item_menu_set_as_current:
                    if (getContext() == null) {
                        return true;
                    }
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.title_activity_currencies)
                            .setMessage(String.format(getString(R.string.currency_set_as_current_message), currency.getName()))
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, (dialog, which) -> {
                                Currency mainCurrency = mDatabase.getCurrencyDao().getMainCurrency();
                                //New rate for old currency
                                double currencyRate = mDatabase.getCurrencyRateDao().getRateForCurrency(currency.getId());

                                CurrencyRate rate = new CurrencyRate(
                                        Calendar.getInstance(Locale.getDefault()).getTime(),
                                        1d / currencyRate,
                                        mainCurrency);
                                mDatabase.getCurrencyRateDao().delete(mDatabase.getCurrencyRateDao().getForCurrency(mainCurrency.getId()));
                                mDatabase.getCurrencyRateDao().add(rate);
                                //Adding new rates for all other currencies
                                for (Currency c : mDatabase.getCurrencyDao().getAll()) {
                                    if (c.getId() != mainCurrency.getId() && c.getId() != currency.getId()) {
                                        rate = new CurrencyRate(
                                                Calendar.getInstance(Locale.getDefault()).getTime(),
                                                mDatabase.getCurrencyRateDao().getRateForCurrency(c.getId()) / currencyRate,
                                                c);
                                        mDatabase.getCurrencyRateDao().delete(mDatabase.getCurrencyRateDao().getForCurrency(c.getId()));
                                        mDatabase.getCurrencyRateDao().add(rate);
                                    }
                                }
                                //New rate for new main currency
                                rate = new CurrencyRate(
                                        Calendar.getInstance(Locale.getDefault()).getTime(),
                                        1d,
                                        currency
                                );
                                mDatabase.getCurrencyRateDao().delete(mDatabase.getCurrencyRateDao().getForCurrency(currency.getId()));
                                mDatabase.getCurrencyRateDao().add(rate);
                                mainCurrency.setMain(false);
                                mDatabase.getCurrencyDao().update(mainCurrency);
                                currency.setMain(true);
                                mDatabase.getCurrencyDao().update(currency);
                                //Clearing "Review" data
                                PreferencesHelper.resetReview(this);
                            })
                            .show();
                    return true;
                case R.id.currency_item_menu_refresh_rate:
                    Calendar today = Calendar.getInstance(Locale.getDefault());
                    DateTimeUtils.resetTime(today);

                    CurrencyRate currencyRate = mDatabase.getCurrencyRateDao().getLatestCurrencyRate(currency.getId());
                    Calendar calendar = Calendar.getInstance(Locale.getDefault());
                    calendar.setTime(currencyRate.getDate());
                    if (calendar.compareTo(today) < 0) {
                        Currency main = mDatabase.getCurrencyDao().getMainCurrency();
                        mCompositeDisposable.add(new CurrencyListService()
                                .getRate(currency.getISOCode(), main.getISOCode())
                                .observeOn(AndroidSchedulers.mainThread())
                                .subscribe(
                                        rateInfo -> {
                                            if (rateInfo != null) {
                                                CurrencyRate rate = new CurrencyRate(rateInfo.UpdateTime, rateInfo.Rate, currency);
                                                mDatabase.getCurrencyDao().add(rate);
                                                mAdapter.notifyItemChanged(position);
                                                PreferencesHelper.resetReview(this);
                                            } else {
                                                Toast.makeText(getContext(), "Rate for " + currency.getISOCode() + " not found", Toast.LENGTH_LONG).show();
                                            }
                                        },
                                        error -> {
                                            Log.e(this.getClass().getSimpleName(), "Update currency rate (main=" + main.getISOCode() + ", currency=" + currency.getISOCode() + ")", error);
                                            Toast.makeText(getContext(), "Error while getting currency rate", Toast.LENGTH_LONG).show();
                                        }));
                    }
                    return true;
            }
        }
        return super.onContextItemSelected(item);
    }

    private void updateUI(View view) {
        if (view == null) {
            return;
        }
        mAdapter = new CurrencyAdapter();
        RecyclerView recyclerView = view.findViewById(R.id.currency_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(mAdapter);
        mDatabase.getCurrencyDao().observeAll().removeObservers(getViewLifecycleOwner());
        mDatabase.getCurrencyDao().observeAll().observe(getViewLifecycleOwner(), currencies -> mAdapter.setItems(currencies));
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
            } else {
                rateTextView.setText(null);
                dateTextView.setText(null);
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_currency_item, contextMenu);

                MenuItem menuItem = contextMenu.findItem(R.id.currency_item_menu_set_as_current);
                if (menuItem != null) {
                    menuItem.setVisible(!currency.isMain());
                }
                menuItem = contextMenu.findItem(R.id.currency_item_menu_refresh_rate);
                if (menuItem != null) {
                    menuItem.setVisible(!currency.isMain());
                }
            }
        }
    }

    private class CurrencyAdapter extends RecyclerView.Adapter<CurrencyHolder> {

        private List<Currency> currencies = new ArrayList<>();
        private int position;

        CurrencyAdapter() {
        }

        @Override
        public int getItemCount() {
            return currencies.size();
        }

        @Override
        public void onBindViewHolder(@NonNull CurrencyHolder holder, int position) {
            Currency currency = currencies.get(position);
            CurrencyRate rate = mDatabase.getCurrencyDao().getRate(currency.getId());
            holder.bind(currency, rate);
        }

        @NonNull
        @Override
        public CurrencyHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            CurrencyHolder viewHolder = new CurrencyHolder(layoutInflater, parent);
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getAdapterPosition());
                return false;
            });
            return viewHolder;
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
