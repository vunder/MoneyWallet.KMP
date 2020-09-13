package ru.alexeystarchikov.moneywallet.Budgets;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;

import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.leinardi.android.speeddial.SpeedDialView;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;
import ru.alexeystarchikov.moneywallet.models.Budget;
import ru.alexeystarchikov.moneywallet.models.BudgetType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper;
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class BudgetListFragment extends Fragment {

    private static final String TAG = BudgetListFragment.class.getName();

    @Inject
    MoneyWalletDatabase mDatabase;

    private RecyclerView mBudgetRecyclerView;
    private BudgetListFragment.BudgetAdapter mAdapter;
    private ScannerHelper.ScanQRCodeLifecycleObserver observer;

    public BudgetListFragment() {
        // Required empty public constructor
    }

    public static BudgetListFragment newInstance() {
        BudgetListFragment fragment = new BudgetListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            observer = new ScannerHelper.ScanQRCodeLifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    result -> ScannerHelper.processScanResult(getActivity(), result.getResultCode(), result.getData())
            );
            getLifecycle().addObserver(observer);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget_list, container, false);
        mBudgetRecyclerView = view.findViewById(R.id.budget_recycler_view);
        mBudgetRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        mAdapter = new BudgetListFragment.BudgetAdapter(getContext(), null);
        mBudgetRecyclerView.setAdapter(mAdapter);

        SpeedDialView speedDialView = view.findViewById(R.id.button_add);
        speedDialView.inflate(R.menu.menu_budgets_add_action);
        speedDialView.setOnActionSelectedListener(actionItem -> {
            if (!mDatabase.getAccountDao().hasItems() && (actionItem.getId() != R.id.add_budget) && getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.transaction_create_title)
                        .setMessage(R.string.transaction_cannot_create_without_accounts)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show();
                return false;
            }

            switch (actionItem.getId()) {
                case R.id.add_budget:
                    Intent budgetIntent = BudgetActivity.Companion.newIntent(getContext(), 0);
                    startActivity(budgetIntent);
                    break;
                case R.id.add_transaction:
                    Intent transactionIntent = TransactionActivity.Companion.newIntent(getContext());
                    startActivity(transactionIntent);
                    break;
                case R.id.add_scheduled_transaction:
                    Intent scheduledTransactionIntent = TransactionActivity.Companion.newScheduledIntent(getContext(), 0);
                    startActivity(scheduledTransactionIntent);
                    break;
                case R.id.scan_qrcode:
                    observer.scan();
                    break;
            }
            return false;
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mDatabase.getBudgetDao().getAllObservable().observe(getViewLifecycleOwner(), budgets -> {
            if (budgets != null) {
                for (Budget budget : budgets) {
                    BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(
                            budget.getType(),
                            budget.getStartDate(),
                            budget.getEndDate()
                    );
                    Date date = budget.getLastUpdate();
                    if (date != null && date.compareTo(budgetTypeHelper.getDateStart()) < 0) {
                        budget.setBalance(BudgetBalanceHelper.getBudgetBalance(budget, mDatabase));
                        budget.setLastUpdate(Calendar.getInstance(Locale.getDefault()).getTime());
                        mDatabase.getBudgetDao().update(budget);
                        return;
                    }
                }
                mAdapter.setData(budgets);
            }
        });
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_budgets, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_budgets_add) {
            Intent budgetIntent = BudgetActivity.Companion.newIntent(getContext(), 0);
            startActivity(budgetIntent);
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
        if (position < 0 || position >= mAdapter.mBudgets.size())
            return super.onContextItemSelected(item);

        Budget budget = mAdapter.mBudgets.get(position);
        switch (item.getItemId()) {
            case R.id.budget_item_menu_edit:
                Intent budgetIntent = BudgetActivity.Companion.newIntent(getContext(), budget.getId());
                startActivity(budgetIntent);
                return true;
            case R.id.budget_item_menu_delete:
                if (getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.budget_delete_title)
                            .setMessage(getString(R.string.budget_delete_message, budget.getName()))
                            .setCancelable(true)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.budget_delete_button_yes, (dialogInterface, what) -> {
                                mDatabase.getBudgetDao().remove(budget);
                                mAdapter.notifyItemRemoved(position);
                            })
                            .show();
                }
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class BudgetHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private TextView mNameTextView;
        private TextView mPeriodTextView;
        private TextView mLimitTextView;
        private TextView mBalanceTextView;
        private TextView mPercentTextView;
        private ProgressBar mProgressBar;
        private Budget mBudget;
        private String dayMonthFormat;

        BudgetHolder(LayoutInflater inflater, ViewGroup parent, String dateFormat) {
            super(inflater.inflate(R.layout.list_item_budget, parent, false));

            this.dayMonthFormat = dateFormat;

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.budget_name);
            mPeriodTextView = itemView.findViewById(R.id.budget_period);
            mLimitTextView = itemView.findViewById(R.id.budget_limit);
            mBalanceTextView = itemView.findViewById(R.id.budget_balance);
            mProgressBar = itemView.findViewById(R.id.budget_progress);
            mPercentTextView = itemView.findViewById(R.id.budget_percent);
            itemView.setOnCreateContextMenuListener(this);
        }

        public void bind(Budget budget, Currency currency) {
            mBudget = budget;

            mNameTextView.setText(mBudget.getName());
            mLimitTextView.setText(currency.amountToText(mBudget.getLimit()));
            mBalanceTextView.setText(currency.amountToText(mBudget.getBalance()));
            double progress = 0;
            if (mBudget.getBalance() != null && mBudget.getLimit().compareTo(BigDecimal.ZERO) != 0) {
                progress = mBudget.getBalance()
                        .divide(mBudget.getLimit(), MathContext.DECIMAL128)
                        .multiply(BigDecimal.valueOf(100))
                        .abs()
                        .doubleValue();
            }
            mProgressBar.setProgress((int) Math.min(progress, 100));
            mPercentTextView.setText(String.format(Locale.getDefault(), "%.2f%%", progress));
            BudgetTypeHelper helper = new BudgetTypeHelper(mBudget.getType(), mBudget.getStartDate(), mBudget.getEndDate());
            SimpleDateFormat dateFormat = null;
            if (mBudget.getType() == BudgetType.Weekly) {
                dateFormat = new SimpleDateFormat("E", Locale.getDefault());
            } else if (mBudget.getType() == BudgetType.Monthly) {
                dateFormat = new SimpleDateFormat(dayMonthFormat, Locale.getDefault());
            } else if (mBudget.getType() == BudgetType.Yearly) {
                dateFormat = new SimpleDateFormat("MMM", Locale.getDefault());
            }
            if (dateFormat != null) {
                String text = dateFormat.format(helper.getDateStart()) +
                        " - " +
                        dateFormat.format(helper.getBudgetDateEnd());
                mPeriodTextView.setText(text);
            }
        }

        @Override
        public void onClick(View view) {
            Intent intent = BudgetDetailsActivity.Companion.newIntent(getContext(), mBudget.getId());
            startActivity(intent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_budget_item, contextMenu);
            }
        }
    }

    private class BudgetAdapter extends RecyclerView.Adapter<BudgetListFragment.BudgetHolder> {
        private String dateFormat;
        private List<Budget> mBudgets;
        private Currency mCurrency;
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        BudgetAdapter(Context context, List<Budget> budgets) {
            mBudgets = budgets;
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
            if (getContext() != null) {
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                mCurrency.setPreserveDecimals(preserveDecimals);
            }
            dateFormat = PreferencesHelper.getTransactionDateFormat(PreferenceManager.getDefaultSharedPreferences(context));
        }

        @Override
        public int getItemCount() {
            return mBudgets != null ? mBudgets.size() : 0;
        }

        @Override
        public void onBindViewHolder(@NonNull BudgetListFragment.BudgetHolder holder, int position) {
            Budget budget = mBudgets.get(position);
            holder.bind(budget, mCurrency);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(holder.getBindingAdapterPosition());
                return false;
            });
        }

        @NonNull
        @Override
        public BudgetListFragment.BudgetHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new BudgetListFragment.BudgetHolder(layoutInflater, parent, dateFormat);
        }

        public void setData(List<Budget> budgets) {
            mBudgets = budgets;
            notifyDataSetChanged();
        }
    }

}
