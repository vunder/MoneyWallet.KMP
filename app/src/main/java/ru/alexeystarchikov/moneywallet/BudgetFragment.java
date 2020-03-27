package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.os.Bundle;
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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;
import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.apptik.widget.multiselectspinner.MultiSelectSpinner;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetDateRangeDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetAccount;
import ru.alexeystarchikov.moneywallet.Models.BudgetCategory;
import ru.alexeystarchikov.moneywallet.Models.BudgetProject;
import ru.alexeystarchikov.moneywallet.Models.BudgetReceiver;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.Models.BudgetTypeTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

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
    @Inject
    MoneyWalletDatabase mDatabase;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        int budgetId = getArguments() != null ?
                getArguments().getInt(ARG_BUDGET_ID, 0) :
                0;

        Activity activity = getActivity();
        if (activity != null) {
            activity.setTitle(budgetId > 0
                    ? R.string.budget_edit_title
                    : R.string.budget_create_title);
        }

        if (getContext() != null) {
            mBudget = budgetId > 0 ? mDatabase.getBudgetDao().get(budgetId) : new Budget();
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            mCurrency.setPreserveDecimals(preserveDecimals);
            if (budgetId > 0) {
                mBudgetCategories = mDatabase.getBudgetDao().getCategories(budgetId);
                mBudgetProjects = mDatabase.getBudgetDao().getProjects(budgetId);
                if (mDatabase.getBudgetDao().hasNullProject(budgetId)) {
                    mBudgetProjects.add(null);
                }
                mBudgetAccounts = mDatabase.getBudgetDao().getAccounts(budgetId);
                mBudgetReceivers = mDatabase.getBudgetDao().getReceivers(budgetId);
                if (mDatabase.getBudgetDao().hasNullReceiver(budgetId)) {
                    mBudgetReceivers.add(null);
                }
            }
        } else {
            mBudget = new Budget();
            mCurrency = new Currency();
        }

        if (savedInstanceState != null) {
            mBudget.setName(savedInstanceState.getString(FIELD_NAME, ""));
            mBudget.setType(BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(FIELD_TYPE)));
            mBudget.setLimit((BigDecimal) savedInstanceState.getSerializable(FIELD_LIMIT));
            if (getContext() != null) {
                //Categories
                String[] ids = savedInstanceState.getString(FIELD_CATEGORIES, "").split(Pattern.quote(","));
                mBudgetCategories.clear();
                for (String stringId : ids) {
                    if (!stringId.equals("null")) {
                        try {
                            int id = Integer.parseInt(stringId);
                            mBudgetCategories.add(mDatabase.getCategoryDao().get(id));
                        } catch (NumberFormatException ignored) {
                        }
                    } else {
                        mBudgetCategories.add(null);
                    }

                }
                //Projects
                ids = savedInstanceState.getString(FIELD_PROJECTS, "").split(Pattern.quote(","));
                mBudgetProjects.clear();
                for (String stringId : ids) {
                    if (!stringId.equals("null")) {
                        try {
                            int id = Integer.parseInt(stringId);
                            mBudgetProjects.add(mDatabase.getProjectDao().get(id));
                        } catch (NumberFormatException ignored) {
                        }
                    } else {
                        mBudgetProjects.add(null);
                    }
                }
                //Accounts
                ids = savedInstanceState.getString(FIELD_ACCOUNTS, "").split(Pattern.quote(","));
                mBudgetAccounts.clear();
                for (String stringId : ids) {
                    try {
                        int id = Integer.parseInt(stringId);
                        mBudgetAccounts.add(mDatabase.getAccountDao().get(id));
                    } catch (NumberFormatException ignored) {
                    }
                }
                //Receivers
                ids = savedInstanceState.getString(FIELD_RECEIVERS, "").split(Pattern.quote(","));
                mBudgetReceivers.clear();
                for (String stringId : ids) {
                    if (!stringId.equals("null")) {
                        try {
                            int id = Integer.parseInt(stringId);
                            mBudgetReceivers.add(mDatabase.getReceiverDao().get(id));
                        } catch (NumberFormatException ignored) {
                        }
                    } else {
                        mBudgetReceivers.add(null);
                    }
                }
            }
        }
    }

    private Disposable mDisposable;
    private Unbinder unbinder;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget, container, false);
        unbinder = ButterKnife.bind(this, view);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        nameInput.setText(mBudget.getName());
        mDisposable = RxTextView.textChanges(nameInput)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(text -> {
                    mBudget.setName(text);
                    nameInput.setError(null);
                });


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
        updateLimitText();
        limitButton.setOnClickListener(v -> {
            AmountDialogFragment dialog = AmountDialogFragment.newInstance(mBudget.getLimit(), mCurrency, true);
            dialog.setAmountDialogListener(amount -> {
                mBudget.setLimit(amount);
                updateLimitText();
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
            List<Category> categoryList = mDatabase.getCategoryDao().all();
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
                    List<Category> categories = mDatabase.getCategoryDao().all();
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
            List<Account> accountList = mDatabase.getAccountDao().all();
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
                    List<Account> accounts = mDatabase.getAccountDao().all();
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
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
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
            ids[i] = mBudgetProjects.get(i) != null
                    ? Integer.toString(mBudgetProjects.get(i).getId())
                    : "null";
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
            ids[i] = mBudgetReceivers.get(i) != null
                    ? Integer.toString(mBudgetReceivers.get(i).getId())
                    : "null";
        }
        outState.putString(FIELD_RECEIVERS, TextUtils.join(",", ids));
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @BindView(R.id.budget_limit)
    Button budgetLimitButton;
    @BindView(R.id.budget_projects)
    Button projectsButton;
    @BindView(R.id.budget_receivers)
    Button receiversButton;
    @BindView(R.id.budget_date_range)
    Button dateRangeButton;
    @BindView(R.id.budget_name)
    TextInputEditText nameInput;

    private void updateLimitText() {
        if (mCurrency != null) {
            budgetLimitButton.setText(mCurrency.amountToText(mBudget.getLimit()));
        }
    }

    private void updateProjects(View view) {
        if (view == null)
            return;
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
        if (view == null)
            return;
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
        if (view == null)
            return;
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

        if (StringUtils.isEmpty(mBudget.getName())) {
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

        boolean needsUpdate;
        if (mBudget.getId() == 0) {
            mBudget.setId((int) mDatabase.getBudgetDao().add(mBudget));
            for (Category category : mBudgetCategories) {
                BudgetCategory budgetCategory = new BudgetCategory(category.getId(), mBudget.getId());
                mDatabase.getBudgetDao().add(budgetCategory);
            }
            for (Account account : mBudgetAccounts) {
                BudgetAccount budgetAccount = new BudgetAccount(account.getId(), mBudget.getId());
                mDatabase.getBudgetDao().add(budgetAccount);
            }
            for (Project project : mBudgetProjects) {
                BudgetProject budgetProject = new BudgetProject();
                budgetProject.setBudgetId(mBudget.getId());
                if (project != null) {
                    budgetProject.setProjectId(project.getId());
                }
                mDatabase.getBudgetDao().add(budgetProject);
            }
            for (Receiver receiver : mBudgetReceivers) {
                BudgetReceiver budgetReceiver = new BudgetReceiver();
                budgetReceiver.setBudgetId(mBudget.getId());
                if (receiver != null) {
                    budgetReceiver.setReceiverId(receiver.getId());
                }
                mDatabase.getBudgetDao().add(budgetReceiver);
            }
            needsUpdate = true;
        } else {
            Budget budget = mDatabase.getBudgetDao().get(mBudget.getId());
            needsUpdate = budget.getType() != mBudget.getType();
            mDatabase.getBudgetDao().update(mBudget);

            //Checking categoriesTree to remove
            List<Category> currentBudgetCategories = mDatabase.getBudgetDao().getCategories(mBudget.getId());
            for (Category category : currentBudgetCategories) {
                if (!mBudgetCategories.contains(category)) {
                    mDatabase.getBudgetDao().removeCategory(mBudget.getId(), category.getId());
                    needsUpdate = true;
                }
            }
            //Checking categoriesTree to add
            currentBudgetCategories = mDatabase.getBudgetDao().getCategories(mBudget.getId());
            for (Category category : mBudgetCategories) {
                if (!currentBudgetCategories.contains(category)) {
                    BudgetCategory budgetCategory = new BudgetCategory(category.getId(), mBudget.getId());
                    mDatabase.getBudgetDao().add(budgetCategory);
                    needsUpdate = true;
                }
            }

            //Checking accounts to remove
            List<Account> currentBudgetAccounts = mDatabase.getBudgetDao().getAccounts(mBudget.getId());
            for (Account account : currentBudgetAccounts) {
                if (!mBudgetAccounts.contains(account)) {
                    mDatabase.getBudgetDao().removeAccount(mBudget.getId(), account.getId());
                    needsUpdate = true;
                }
            }
            //Checking accounts to add
            for (Account account : mBudgetAccounts) {
                if (!currentBudgetAccounts.contains(account)) {
                    BudgetAccount budgetAccount = new BudgetAccount(account.getId(), mBudget.getId());
                    mDatabase.getBudgetDao().add(budgetAccount);
                    needsUpdate = true;
                }
            }

            //Checking projects to remove
            List<Project> currentBudgetProjects = mDatabase.getBudgetDao().getProjects(mBudget.getId());
            if (mDatabase.getBudgetDao().hasNullProject(mBudget.getId())) {
                currentBudgetProjects.add(null);
            }
            for (Project project : currentBudgetProjects) {
                if (!mBudgetProjects.contains(project)) {
                    if (project != null) {
                        mDatabase.getBudgetDao().removeProject(mBudget.getId(), project.getId());
                    } else {
                        mDatabase.getBudgetDao().removeEmptyProject(mBudget.getId());
                    }
                    needsUpdate = true;
                }
            }
            //Checking projects to add
            for (Project project : mBudgetProjects) {
                if (!currentBudgetProjects.contains(project)) {
                    if (project != null) {
                        BudgetProject budgetProject = new BudgetProject(project.getId(), mBudget.getId());
                        mDatabase.getBudgetDao().add(budgetProject);
                    } else {
                        mDatabase.getBudgetDao().addEmptyProject(mBudget.getId());
                    }
                    needsUpdate = true;
                }
            }

            //Checking receivers to remove
            List<Receiver> currentBudgetReceivers = mDatabase.getBudgetDao().getReceivers(mBudget.getId());
            if (mDatabase.getBudgetDao().hasNullReceiver(mBudget.getId())) {
                currentBudgetReceivers.add(null);
            }
            for (Receiver receiver : currentBudgetReceivers) {
                if (!mBudgetReceivers.contains(receiver)) {
                    if (receiver != null) {
                        mDatabase.getBudgetDao().removeReceiver(mBudget.getId(), receiver.getId());
                    } else {
                        mDatabase.getBudgetDao().removeEmptyReceiver(mBudget.getId());
                    }
                    needsUpdate = true;
                }
            }
            //Checking receivers to add
            for (Receiver receiver : mBudgetReceivers) {
                if (!currentBudgetReceivers.contains(receiver)) {
                    if (receiver != null) {
                        BudgetReceiver budgetReceiver = new BudgetReceiver(receiver.getId(), mBudget.getId());
                        mDatabase.getBudgetDao().add(budgetReceiver);
                    } else {
                        mDatabase.getBudgetDao().addEmptyReceiver(mBudget.getId());
                    }
                    needsUpdate = true;
                }
            }
        }
        if (needsUpdate) {
            mBudget.setBalance(BudgetBalanceHelper.getBudgetBalance(mBudget.getId(), mDatabase));
            mBudget.setLastUpdate(Calendar.getInstance(Locale.getDefault()).getTime());
            mDatabase.getBudgetDao().update(mBudget);
        }
        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }
}
