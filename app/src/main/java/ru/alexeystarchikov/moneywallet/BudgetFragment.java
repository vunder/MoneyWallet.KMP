package ru.alexeystarchikov.moneywallet;

import android.database.Cursor;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.Fragment;
import android.support.v7.app.AppCompatActivity;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import java.math.BigDecimal;
import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import io.apptik.widget.multiselectspinner.MultiSelectSpinner;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetDateRangeDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetCategory;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.Models.BudgetTypeTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class BudgetFragment extends Fragment {

    private static final String ARG_BUDGET_ID = "BUDGET_ID";

    public static BudgetFragment newInstance(int budgetId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BUDGET_ID, budgetId);

        BudgetFragment fragment = new BudgetFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_NAME = "NAME";
    private static final String FIELD_TYPE = "TYPE";
    private static final String FIELD_LIMIT = "LIMIT";
    private static final String FIELD_CATEGORIES = "CATEGORIES";
    private static final String FIELD_PROJECTS = "PROJECTS";
    private static final String FIELD_RECEIVERS = "RECEIVERS";
    private static final String FIELD_ACCOUNTS = "ACCOUNTS";

    private Budget mBudget;
    private Currency mCurrency;
    private List<Category> mBudgetCategories = new ArrayList<>();
    private List<Project> mBudgetProjects = new ArrayList<>();
    private List<Account> mBudgetAccounts = new ArrayList<>();
    private List<Receiver> mBudgetReceivers = new ArrayList<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int budgetId = getArguments() != null ?
                getArguments().getInt(ARG_BUDGET_ID, 0) :
                0;

        if (getContext() != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            mBudget = budgetId > 0 ? db.getBudgetDao().get(budgetId) : new Budget();
            mCurrency = db.getCurrencyDao().getMainCurrency();
            if (budgetId > 0) {
                mBudgetCategories = db.getBudgetDao().getCategories(budgetId);
                mBudgetProjects = db.getBudgetDao().getProjects(budgetId);
                mBudgetAccounts = db.getBudgetDao().getAccounts(budgetId);
                mBudgetReceivers = db.getBudgetDao().getReceivers(budgetId);
            }
        } else {
            mBudget = new Budget();
            mCurrency = new Currency();
        }

        if (savedInstanceState != null) {
            mBudget.setName(savedInstanceState.getString(FIELD_NAME));
            mBudget.setType(BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(FIELD_TYPE)));
            mBudget.setLimit((BigDecimal)savedInstanceState.getSerializable(FIELD_LIMIT));
            if (getContext() != null) {
                //Categories
                String[] ids = TextUtils.split(savedInstanceState.getString(FIELD_CATEGORIES), ",");
                mBudgetCategories.clear();
                MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                for (String stringId : ids) {
                    mBudgetCategories.add(db.getCategoryDao().get(Integer.parseInt(stringId)));
                }
                //Projects
                ids = TextUtils.split(savedInstanceState.getString(FIELD_PROJECTS), ",");
                mBudgetProjects.clear();
                for (String stringId : ids) {
                    mBudgetProjects.add(!stringId.equals("null") ? db.getProjectDao().get(Integer.parseInt(stringId)) : null);
                }
                //Accounts
                ids = TextUtils.split(savedInstanceState.getString(FIELD_ACCOUNTS), ",");
                mBudgetAccounts.clear();
                for (String stringId : ids) {
                    mBudgetAccounts.add(db.getAccountDao().get(Integer.parseInt(stringId)));
                }
                //Receivers
                ids = TextUtils.split(savedInstanceState.getString(FIELD_RECEIVERS), ",");
                mBudgetReceivers.clear();
                for (String stringId : ids) {
                    mBudgetReceivers.add(!stringId.equals("null") ? db.getReceiverDao().get(Integer.parseInt(stringId)) : null);
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget, container, false);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        TextInputEditText nameInput = view.findViewById(R.id.budget_name);
        nameInput.setText(mBudget.getName());

        Spinner typeSpinner = view.findViewById(R.id.budget_type);
        if (getContext() != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, new String[]{
                    getString(R.string.budget_type_weekly),
                    getString(R.string.budget_type_monthly),
                    getString(R.string.budget_type_yearly)
            });
            typeSpinner.setAdapter(adapter);
        }
        typeSpinner.setSelection(BudgetTypeTypeConverter.toInt(mBudget.getType()));
        typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                BudgetType type = BudgetTypeTypeConverter.toEnum(position);
                if (mBudget.getType() != type) {
                    mBudget.setType(BudgetTypeTypeConverter.toEnum(position));
                    updateDateRange(getView());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });

        Button limitButton = view.findViewById(R.id.budget_limit);
        updateLimitText(view);
        limitButton.setOnClickListener(v -> {
            AmountDialogFragment dialog = AmountDialogFragment.newInstance(mBudget.getLimit(), mCurrency, true);
            dialog.setAmountDialogListener(amount -> {
                mBudget.setLimit(amount);
                updateLimitText(getView());
            });
            if (getActivity() != null) {
                dialog.show(getActivity().getSupportFragmentManager(), "BudgetLimitEditDialog");
            }
        });

        if (getContext() != null) {
            //Categories
            ArrayAdapter<String> categoriesAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_list_item_multiple_choice
            );
            List<Category> categoryList = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCategoryDao()
                    .all();
            for (Category category : categoryList) {
                categoriesAdapter.add(category.getFullName());
            }
            MultiSelectSpinner categoriesSpinner = view.findViewById(R.id.budget_categories);
            categoriesSpinner.setListAdapter(categoriesAdapter);
            for (int i = 0; i < categoryList.size(); ++i) {
                if (mBudgetCategories.contains(categoryList.get(i))) {
                    categoriesSpinner.selectItem(i, true);
                }
            }
            categoriesSpinner.setListener(selected -> {
                if (selected != null) {
                    MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                    List<Category> categories = db.getCategoryDao().all();
                    mBudgetCategories.clear();
                    for (int i = 0; i < selected.length; ++i) {
                        if (selected[i]) {
                            mBudgetCategories.add(categories.get(i));
                        }
                    }
                }
            });
            //Projects
            Button projectsButton = view.findViewById(R.id.budget_projects);
            updateProjects(view);
            projectsButton.setOnClickListener(v -> {
                BudgetProjectSelectionDialogFragment fragment = BudgetProjectSelectionDialogFragment.newInstance(mBudgetProjects);
                fragment.setOnBudgetProjectSelectionDialogListener(projects -> {
                    if (projects != null) {
                        mBudgetProjects.clear();
                        mBudgetProjects.addAll(projects);
                    }
                    updateProjects(getView());
                });
                fragment.show(getActivity().getSupportFragmentManager(), "BudgetProjectsSelectionDialog");
            });
            //Accounts
            ArrayAdapter<String> accountsAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_list_item_multiple_choice
            );
            List<Account> accountList = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getAccountDao()
                    .all();
            for (Account account : accountList) {
                accountsAdapter.add(account.getName());
            }
            MultiSelectSpinner accountsSpinner = view.findViewById(R.id.budget_accounts);
            accountsSpinner.setListAdapter(accountsAdapter);
            for (int i = 0; i < accountList.size(); ++i) {
                if (mBudgetAccounts.contains(accountList.get(i))) {
                    accountsSpinner.selectItem(i, true);
                }
            }
            accountsSpinner.setListener(selected -> {
                if (selected != null) {
                    MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                    List<Account> accounts = db.getAccountDao().all();
                    mBudgetAccounts.clear();
                    for (int i = 0; i < selected.length; ++i) {
                        if (selected[i]) {
                            mBudgetAccounts.add(accounts.get(i));
                        }
                    }
                }
            });
            //Receivers
            Button receiversButton = view.findViewById(R.id.budget_receivers);
            updateReceivers(view);
            receiversButton.setOnClickListener(v -> {
                BudgetReceiverSelectionDialogFragment fragment = BudgetReceiverSelectionDialogFragment.newInstance(mBudgetReceivers);
                fragment.setOnBudgetReceiverSelectionDialogListener(receivers -> {
                    if (receivers != null) {
                        mBudgetReceivers.clear();
                        mBudgetReceivers.addAll(receivers);
                    }
                    updateReceivers(getView());
                });
                fragment.show(getActivity().getSupportFragmentManager(), "BudgetReceiversSelectionDialog");
            });
        }
        //Date range
        Button dateRangeButton = view.findViewById(R.id.budget_date_range);
        dateRangeButton.setOnClickListener(v -> {
            BudgetDateRangeDialogFragment fragment = BudgetDateRangeDialogFragment.newInstance(mBudget.getType(),
                    mBudget.getStartDate(), mBudget.getEndDate());
            fragment.setOnSelectListener((dateStart, dateEnd) -> {
                mBudget.setStartDate(dateStart);
                mBudget.setEndDate(dateEnd);
                updateDateRange(getView());
            });
            fragment.show(getActivity().getSupportFragmentManager(), "BudgetDateRangeSelectionDialog");
        });
        updateDateRange(view);

        view.findViewById(R.id.budget_save).setOnClickListener(v -> saveBudget());

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(FIELD_NAME, mBudget.getName());
        outState.putInt(FIELD_TYPE, BudgetTypeTypeConverter.toInt(mBudget.getType()));
        outState.putSerializable(FIELD_LIMIT, mBudget.getLimit());
        //Categories
        String[] ids = new String[mBudgetCategories.size()];
        for (int i = 0; i < mBudgetCategories.size(); ++i) {
            ids[i] = Integer.toString(mBudgetCategories.get(i).getId());
        }
        outState.putString(FIELD_CATEGORIES, TextUtils.join(",", ids));
        //Projects
        ids = new String[mBudgetProjects.size()];
        for (int i = 0; i < mBudgetProjects.size(); ++i) {
            ids[i] = mBudgetProjects != null ? Integer.toString(mBudgetProjects.get(i).getId()) : "null";
        }
        outState.putString(FIELD_PROJECTS, TextUtils.join(",", ids));
        //Accounts
        ids = new String[mBudgetAccounts.size()];
        for (int i = 0; i < mBudgetAccounts.size(); ++i) {
            ids[i] = Integer.toString(mBudgetAccounts.get(i).getId());
        }
        outState.putString(FIELD_ACCOUNTS, TextUtils.join(",", ids));
        //Receivers
        ids = new String[mBudgetReceivers.size()];
        for (int i = 0; i < mBudgetReceivers.size(); ++i) {
            ids[i] = mBudgetReceivers.get(i) != null ? Integer.toString(mBudgetReceivers.get(i).getId()) : "null";
        }
        outState.putString(FIELD_RECEIVERS, TextUtils.join(",", ids));
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void updateLimitText(View view) {
        ((Button)view.findViewById(R.id.budget_limit)).setText(mCurrency.amountToText(mBudget.getLimit()));
    }

    private void updateProjects(View view) {
        Button projectsButton = view.findViewById(R.id.budget_projects);
        if (mBudgetProjects.isEmpty()) {
            projectsButton.setText(R.string.budget_projects_any);
        } else {
            String[] projectNames = new String[mBudgetProjects.size()];
            int index = 0;
            if (mBudgetProjects.contains(null)) {
                projectNames[index++] = getString(R.string.budget_projects_empty);
            }
            for (Project project : mBudgetProjects) {
                if (project != null) {
                    projectNames[index++] = project.getName();
                }
            }
            projectsButton.setText(TextUtils.join(", ", projectNames));
        }
    }

    private void updateReceivers(View view) {
        Button receiversButton = view.findViewById(R.id.budget_receivers);
        if (mBudgetReceivers.isEmpty()) {
            receiversButton.setText(R.string.budget_receivers_any);
        } else {
            String[] receiverNames = new String[mBudgetReceivers.size()];
            int index = 0;
            if (mBudgetReceivers.contains(null)) {
                receiverNames[index++] = getString(R.string.budget_receivers_empty);
            }
            for (Receiver receiver : mBudgetReceivers) {
                if (receiver != null) {
                    receiverNames[index++] = receiver.getName();
                }
            }
            receiversButton.setText(TextUtils.join(", ", receiverNames));
        }
    }

    private void updateDateRange(View view) {
        Button dateRangeButton = view.findViewById(R.id.budget_date_range);
        DateFormatSymbols dfs = DateFormatSymbols.getInstance(Locale.getDefault());
        int dateStart = mBudget.getStartDate() != null ? mBudget.getStartDate() : 1;
        int dateEnd = mBudget.getEndDate() != null ? mBudget.getEndDate() : 31;
        if (mBudget.getType() == BudgetType.Weekly) {
            dateStart = Math.min(Math.max(1, dateStart), 7);
            dateEnd = Math.min(Math.max(1, dateEnd), 7);
            dateRangeButton.setText(String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.getWeekdays()[(dateStart + 1) % 7],
                    dfs.getWeekdays()[(dateEnd + 1) % 7])
            );
        } else if (mBudget.getType() == BudgetType.Monthly) {
            dateStart = Math.min(Math.max(1, dateStart), 31);
            dateEnd = Math.min(Math.max(1, dateEnd), 31);
            dateRangeButton.setText(String.format(Locale.getDefault(), "%d - %d", dateStart, dateEnd));
        } else {//if (mBudget.getType() == BudgetType.Yearly) {
            dateStart = Math.min(Math.max(1, dateStart), 12);
            dateEnd = Math.min(Math.max(1, dateEnd), 12);
            dateRangeButton.setText(String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.getMonths()[dateStart - 1],
                    dfs.getMonths()[dateEnd - 1])
            );
        }
    }

    private void saveBudget() {
        if (getView() == null) {
            return;
        }

        TextInputEditText nameInput = getView().findViewById(R.id.budget_name);
        if (mBudget.getName() == null || mBudget.getName().isEmpty()) {
            nameInput.setError(getString(R.string.budget_name_empty));
            return;
        } else {
            nameInput.setError(null);
        }
        if (mBudgetCategories.isEmpty()) {
            Toast.makeText(getContext(), R.string.budget_categories_empty_message, Toast.LENGTH_SHORT).show();
            return;
        }

        if (getContext() == null) {
            return;
        }

        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
        boolean needsUpdate;
        if (mBudget.getId() == 0) {
            mBudget.setId((int) db.getBudgetDao().add(mBudget));
            for (Category category : mBudgetCategories) {
                BudgetCategory budgetCategory = new BudgetCategory(category.getId(), mBudget.getId());
                db.getBudgetDao().add(budgetCategory);
            }
            needsUpdate = true;
        } else {
            Budget budget = db.getBudgetDao().get(mBudget.getId());
            needsUpdate = budget.getType() != mBudget.getType();
            db.getBudgetDao().update(mBudget);
            List<Category> budgetCategories = db.getBudgetDao().getCategories(mBudget.getId());
            //Checking categories to remove
            for (Category category : budgetCategories) {
                if (!mBudgetCategories.contains(category)) {
                    db.getBudgetDao().removeCategory(mBudget.getId(), category.getId());
                    needsUpdate = true;
                }
            }
            //Checking categories to add
            budgetCategories = db.getBudgetDao().getCategories(mBudget.getId());
            for (Category category : mBudgetCategories) {
                if (!budgetCategories.contains(category)) {
                    BudgetCategory budgetCategory = new BudgetCategory(category.getId(), mBudget.getId());
                    db.getBudgetDao().add(budgetCategory);
                    needsUpdate = true;
                }
            }
        }
        if (needsUpdate) {
            mBudget.setBalance(null);
            mBudget.setLastUpdate(Calendar.getInstance(Locale.getDefault()).getTime());
            //Summing transactions
            StringBuilder queryBuilder = new StringBuilder(String.format("SELECT TOTAL(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID)", SQLQueryHelper.getCurrencyRateStatement()));
            queryBuilder.append(" WHERE (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (Account.ConsiderBalance=1)");
            String[] ids;
            if (!mBudgetAccounts.isEmpty()) {
                ids = new String[mBudgetAccounts.size()];
                for (int i = 0; i < mBudgetAccounts.size(); ++i) {
                    ids[i] = Integer.toString(mBudgetAccounts.get(i).getId());
                }
                queryBuilder
                        .append(" AND (\"Transaction\".AccountAccountID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))");
            }
            ids = new String[mBudgetCategories.size()];
            for (int i = 0; i < mBudgetCategories.size(); ++i) {
                ids[i] = Integer.toString(mBudgetCategories.get(i).getId());
            }
            queryBuilder
                    .append(" AND (\"Transaction\".CategoryCategoryID IN (")
                    .append(TextUtils.join(",", ids))
                    .append("))");
            if (!mBudgetProjects.isEmpty()) {
                queryBuilder.append(" AND (");
                boolean hasNull = mBudgetProjects.contains(null);
                if (!hasNull || mBudgetProjects.size() > 1) {
                    ids = new String[hasNull ? mBudgetProjects.size() - 1 : mBudgetProjects.size()];
                    int index = 0;
                    for (Project project : mBudgetProjects) {
                        if (project != null) {
                            ids[index++] = Integer.toString(project.getId());
                        }
                    }
                    queryBuilder
                            .append("(\"Transaction\".ProjectProjectID IN (")
                            .append(TextUtils.join(",", ids))
                            .append("))");
                }
                if (hasNull)
                {
                    if (mBudgetProjects.size() > 1)
                        queryBuilder.append(" OR ");
                    queryBuilder.append("(\"Transaction\".ProjectProjectID IS NULL)");
                }
                queryBuilder.append(")");
            }
            if (!mBudgetReceivers.isEmpty()) {
                queryBuilder.append(" AND (");
                boolean hasNull = mBudgetReceivers.contains(null);
                if (!hasNull || mBudgetReceivers.size() > 1) {
                    ids = new String[hasNull ? mBudgetReceivers.size() - 1 : mBudgetReceivers.size()];
                    int index = 0;
                    for (Receiver receiver : mBudgetReceivers) {
                        if (receiver != null) {
                            ids[index++] = Integer.toString(receiver.getId());
                        }
                    }
                    queryBuilder
                            .append("(\"Transaction\".ReceiverReceiverID IN (")
                            .append(TextUtils.join(",", ids))
                            .append("))");
                }
                if (hasNull)
                {
                    if (mBudgetReceivers.size() > 1)
                        queryBuilder.append(" OR ");
                    queryBuilder.append("(\"Transaction\".ReceiverReceiverID IS NULL)");
                }
                queryBuilder.append(")");
            }
            BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(mBudget.getType());
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Cursor cursor = db.getOpenHelper().getReadableDatabase().query(queryBuilder.toString(), new Object[] { sdf.format(budgetTypeHelper.getDateStart()), sdf.format(budgetTypeHelper.getDateEnd()) });
            double sum = 0;
            if (cursor.moveToNext()) {
                sum = cursor.getDouble(0);
            }
            //Summing splits
            queryBuilder = new StringBuilder(String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON Split.ParentTransactionTransactionID=\"Transaction\".TransactionID JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID)", SQLQueryHelper.getCurrencyRateStatement()));
            queryBuilder.append(" WHERE (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (Account.ConsiderBalance=1)");
            if (!mBudgetAccounts.isEmpty()) {
                ids = new String[mBudgetAccounts.size()];
                for (int i = 0; i < mBudgetAccounts.size(); ++i) {
                    ids[i] = Integer.toString(mBudgetAccounts.get(i).getId());
                }
                queryBuilder
                        .append(" AND (\"Transaction\".AccountAccountID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))");
            }
            ids = new String[mBudgetCategories.size()];
            for (int i = 0; i < mBudgetCategories.size(); ++i) {
                ids[i] = Integer.toString(mBudgetCategories.get(i).getId());
            }
            queryBuilder
                    .append(" AND (Split.CategoryCategoryID IN (")
                    .append(TextUtils.join(",", ids))
                    .append("))");
            if (!mBudgetProjects.isEmpty()) {
                queryBuilder.append(" AND (");
                boolean hasNull = mBudgetProjects.contains(null);
                if (!hasNull || mBudgetProjects.size() > 1) {
                    ids = new String[hasNull ? mBudgetProjects.size() - 1 : mBudgetProjects.size()];
                    int index = 0;
                    for (Project project : mBudgetProjects) {
                        if (project != null) {
                            ids[index++] = Integer.toString(project.getId());
                        }
                    }
                    queryBuilder
                            .append("(Split.ProjectProjectID IN (")
                            .append(TextUtils.join(",", ids))
                            .append("))");
                }
                if (hasNull)
                {
                    if (mBudgetProjects.size() > 1)
                        queryBuilder.append(" OR ");
                    queryBuilder.append("(Split.ProjectProjectID IS NULL)");
                }
                queryBuilder.append(")");
            }
            cursor = db.getOpenHelper().getReadableDatabase().query(queryBuilder.toString(), new Object[] { sdf.format(budgetTypeHelper.getDateStart()), sdf.format(budgetTypeHelper.getDateEnd()) });
            if (cursor.moveToNext()) {
                sum += cursor.getDouble(0);
            }
            mBudget.setBalance(BigDecimal.valueOf(sum));
            mBudget.setLastUpdate(Calendar.getInstance(Locale.getDefault()).getTime());
            db.getBudgetDao().update(mBudget);
        }
        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }
}
