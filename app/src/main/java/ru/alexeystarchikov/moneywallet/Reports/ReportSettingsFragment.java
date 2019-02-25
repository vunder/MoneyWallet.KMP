package ru.alexeystarchikov.moneywallet.Reports;

import android.app.AlertDialog;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.ProjectsSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.ReportDateRangeDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReportSettingsFragment extends Fragment {

    public static ReportSettingsFragment newInstance() {
        ReportSettingsFragment fragment = new ReportSettingsFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public ReportSettingsFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @Inject
    MoneyWalletDatabase mDatabase;
    private CustomReportViewModel mViewModel;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                    .get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                        .get(presenter.ReportType);
            }
        }
    }

    private Unbinder mUnbinder;
    @BindView(R.id.report_settings_recycler_view)
    RecyclerView mRecyclerView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_settings, container, false);

        mUnbinder = ButterKnife.bind(this, view);
        updateUI();

        return view;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();
        mCompositeDisposable.dispose();

        super.onDestroyView();
    }

    private void updateUI() {
        ReportSettingsAdapter adapter = new ReportSettingsAdapter(mViewModel.GetReportSettings());
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setAdapter(adapter);
    }

    private class ReportSettingsHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private ReportSettings mReportSettings;
        private TextView mTitle;
        private TextView mValue;

        private ReportSettingsHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_settings, parent, false));

            mTitle = itemView.findViewById(R.id.settings_title);
            mValue = itemView.findViewById(R.id.settings_value);
            itemView.setOnClickListener(this);
        }

        private void bind(ReportSettings reportSettings) {
            mReportSettings = reportSettings;
            ReportConfiguration configuration = mViewModel.getConfiguration();
            switch (mReportSettings) {
                case Dates:
                    mTitle.setText(R.string.report_settings_dates);
                    ReportDateRange dateRange = mViewModel.getDateRange();
                    switch (dateRange) {
                        case Months1:
                            mValue.setText(R.string.report_settings_dates_month1);
                            break;
                        case PrevMonth:
                            mValue.setText(R.string.report_settings_dates_prev_month);
                            break;
                        case Months3:
                            mValue.setText(R.string.report_settings_dates_months3);
                            break;
                        case HalfYear:
                            mValue.setText(R.string.report_settings_dates_half_year);
                            break;
                        case Year:
                            mValue.setText(R.string.report_settings_dates_year);
                            break;
                        case AllTheTime:
                            mValue.setText(R.string.report_settings_dates_all_the_time);
                            break;
                        default:
                            Date[] dates = new Date[2];
                            configuration.getDateRange(dates, dateRange);
                            DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT);
                            mValue.setText(String.format("%s - %s", dateFormat.format(dates[0]), dateFormat.format(dates[1])));
                            break;
                    }
                    break;
                case Accounts:
                    mTitle.setText(R.string.report_settings_accounts);
                    int[] accounts = configuration.getAccounts();
                    if (accounts == null || accounts.length == 0) {
                        mValue.setText(R.string.report_settings_accounts_all_accounts);
                    } else {
                        Arrays.sort(accounts);
                        String[] accountNames = new String[Math.min(accounts.length, 3)];
                        for (int i = 0; i < accountNames.length; ++i) {
                            accountNames[i] = mDatabase.getAccountDao().get(accounts[i]).getName();
                        }
                        String value = TextUtils.join(", ", accountNames);
                        if (accounts.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case SingleAccount:
                    mTitle.setText(R.string.report_settings_single_account);
                    int accountId = configuration.getAccountId();
                    Account account = accountId > 0 ?
                            mDatabase.getAccountDao().get(accountId) :
                            mDatabase.getAccountDao().first();
                    mValue.setText(account.getName());
                    break;
                case Categories:
                    mTitle.setText(R.string.report_settings_categories);
                    int[] categories = configuration.getCategories();
                    boolean includeEmpty = configuration.considerEmptyCategory();
                    if (categories == null || categories.length == 0) {
                        if (includeEmpty) {
                            mValue.setText(R.string.report_settings_categories_any_category);
                        } else {
                            mValue.setText(R.string.report_settings_categories_all_not_empty_category);
                        }
                    } else {
                        List<String> categoryNames = new ArrayList<>();
                        if (includeEmpty) {
                            categoryNames.add(getString(R.string.report_settings_categories_empty_category));
                        }
                        Arrays.sort(categories);
                        int max = 3 - (includeEmpty ? 1 : 0);
                        max = Math.min(max, categories.length);
                        for (int i = 0; i < max; ++i) {
                            categoryNames.add(mDatabase.getCategoryDao().get(categories[i]).getName());
                        }
                        String value = TextUtils.join(", ", categoryNames);
                        if (categories.length > Math.min((includeEmpty ? 2 : 3), categories.length)) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case Projects:
                    mTitle.setText(R.string.report_settings_projects);
                    int[] projects = configuration.getProjects();
                    includeEmpty = configuration.considerEmptyProject();
                    if (projects == null || projects.length == 0) {
                        if (includeEmpty) {
                            mValue.setText(R.string.report_settings_projects_any_project);
                        } else {
                            mValue.setText(R.string.report_settings_projects_all_not_empty_project);
                        }
                    } else {
                        List<String> projectNames = new ArrayList<>();
                        if (includeEmpty) {
                            projectNames.add(getString(R.string.report_settings_projects_empty_project));
                        }
                        Arrays.sort(projects);
                        int max = 3 - (includeEmpty ? 1 : 0);
                        max = Math.min(max, projects.length);
                        for (int i = 0; i < max; ++i) {
                            projectNames.add(mDatabase.getProjectDao().get(projects[i]).getName());
                        }
                        String value = TextUtils.join(", ", projectNames);
                        if (projects.length > Math.min((includeEmpty ? 2 : 3), projects.length)) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case Receivers:
                    mTitle.setText(R.string.report_settings_receivers);
                    int[] receivers = configuration.getReceivers();
                    includeEmpty = configuration.considerEmptyReceiver();
                    if (receivers == null || receivers.length == 0) {
                        if (includeEmpty) {
                            mValue.setText(R.string.report_settings_receivers_any_receiver);
                        } else {
                            mValue.setText(R.string.report_settings_receivers_all_not_empty_receiver);
                        }
                    } else {
                        List<String> receiverNames = new ArrayList<>();
                        if (includeEmpty) {
                            receiverNames.add(getString(R.string.report_settings_receivers_empty_receiver));
                        }
                        Arrays.sort(receivers);
                        int max = 3 - (includeEmpty ? 1 : 0);
                        max = Math.min(max, receivers.length);
                        for (int i = 0; i < 3 - max; ++i) {
                            receiverNames.add(mDatabase.getReceiverDao().get(receivers[i]).getName());
                        }
                        String value = TextUtils.join(", ", receiverNames);
                        if (receivers.length > Math.min((includeEmpty ? 2 : 3), receivers.length)) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case AtLeastOneProject:
                    mTitle.setText(R.string.report_settings_at_least_one_project);
                    projects = configuration.getCategories();
                    if (projects == null || projects.length == 0) {
                        mValue.setText("???");
                    } else {
                        Arrays.sort(projects);
                        String[] projectNames = new String[Math.min(projects.length, 3)];
                        for (int i = 0; i < projectNames.length; ++i) {
                            projectNames[i] = mDatabase.getProjectDao().get(projects[i]).getName();
                        }
                        String value = TextUtils.join(", ", projectNames);
                        if (projects.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case IncomeCategories:
                    mTitle.setText(R.string.report_settings_income_categories);
                    categories = configuration.getCategories();
                    if (categories == null || categories.length == 0) {
                        mValue.setText(R.string.report_settings_categories_all_income_categories);
                    } else {
                        Arrays.sort(categories);
                        String[] categoryNames = new String[Math.min(categories.length, 3)];
                        for (int i = 0; i < categoryNames.length; ++i) {
                            categoryNames[i] = mDatabase.getCategoryDao().get(categories[i]).getName();
                        }
                        String value = TextUtils.join(", ", categoryNames);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case ExpenseCategories:
                    mTitle.setText(R.string.report_settings_expense_categories);
                    categories = configuration.getCategories();
                    if (categories == null || categories.length == 0) {
                        mValue.setText(R.string.report_settings_categories_all_expense_categories);
                    } else {
                        Arrays.sort(categories);
                        String[] categoryNames = new String[Math.min(categories.length, 3)];
                        for (int i = 0; i < categoryNames.length; ++i) {
                            categoryNames[i] = mDatabase.getCategoryDao().get(categories[i]).getName();
                        }
                        String value = TextUtils.join(", ", categoryNames);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case TransactionConfirmStatus:
                    mTitle.setText(R.string.report_settings_transaction_confirmation_status);
                    switch (configuration.confirmation()) {
                        case AnyTransaction:
                            mValue.setText(R.string.report_settings_transaction_confirmation_status_any_transaction);
                            break;
                        case ConfirmedTransactions:
                            mValue.setText(R.string.report_settings_transaction_confirmation_status_confirmed_transactions);
                            break;
                        case NotConfirmedTransactions:
                            mValue.setText(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions);
                            break;
                    }
                    break;
                case ReportCurrency:
                    mTitle.setText(R.string.report_settings_report_currency);
                    int currencyId = configuration.getCurrencyId();
                    if (currencyId <= 0 || currencyId == mDatabase.getCurrencyDao().getMainCurrency().getId()) {
                        mValue.setText(R.string.currency_maincurrency);
                    } else {
                        Currency currency = mDatabase.getCurrencyDao().get(currencyId);
                        mValue.setText(String.format("%s, %s", currency.getName(), currency.getSuffix()));
                    }
                    break;
                case ReportFrequency:
                    mTitle.setText(R.string.report_settings_report_frequency);
                    switch (mViewModel.getFrequency()) {
                        case Day:
                            mValue.setText(R.string.report_settings_report_frequency_day);
                            break;
                        case Week:
                            mValue.setText(R.string.report_settings_report_frequency_week);
                            break;
                        case Month:
                            mValue.setText(R.string.report_settings_report_frequency_month);
                            break;
                        case Year:
                            mValue.setText(R.string.report_settings_report_frequency_year);
                            break;
                    }
                    break;
                case AtLeastOneReceiver:
                    mTitle.setText(R.string.report_settings_at_least_one_receiver);
                    receivers = configuration.getReceivers();
                    if (receivers == null || receivers.length == 0) {
                        mValue.setText(R.string.report_settings_receivers_all_not_empty_receiver);
                    } else {
                        Arrays.sort(receivers);
                        String[] receiverNames = new String[Math.min(receivers.length, 3)];
                        for (int i = 0; i < receiverNames.length; ++i) {
                            receiverNames[i] = mDatabase.getReceiverDao().get(receivers[i]).getName();
                        }
                        String value = TextUtils.join(", ", receiverNames);
                        if (receivers.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case SplitsCategories:
                    mTitle.setText(R.string.report_settings_split_categories);
                    mValue.setText(
                            configuration.splitCategories() ?
                                    R.string.report_settings_split_categories_true :
                                    R.string.report_settings_split_categories_false
                    );
                    break;
                case SeveralCategories:
                    mTitle.setText(R.string.report_settings_several_categories);
                    categories = configuration.getCategories();
                    if (categories == null || categories.length == 0) {
                        mValue.setText("???");
                    } else {
                        Arrays.sort(categories);
                        String[] categoryNames = new String[Math.min(categories.length, 3)];
                        for (int i = 0; i < categoryNames.length; ++i) {
                            categoryNames[i] = mDatabase.getCategoryDao().get(categories[i]).getName();
                        }
                        String value = TextUtils.join(", ", categoryNames);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        mValue.setText(value);
                    }
                    break;
                case IncludeSubcategories:
                    mTitle.setText(R.string.report_settings_include_subcategories);
                    mValue.setText(mViewModel.getConfiguration().includeSubcategories() ?
                            R.string.report_settings_include_subcategories_true :
                            R.string.report_settings_include_subcategories_false);
                    break;
            }
        }

        @Override
        public void onClick(View view) {
            ReportConfiguration configuration = mViewModel.getConfiguration();
            switch (mReportSettings) {
                case Dates:
                    if (getActivity() != null) {
                        ReportDateRangeDialogFragment dialog = new ReportDateRangeDialogFragment();
                        dialog.setOnApply(this::refresh);
                        dialog.show(getActivity().getSupportFragmentManager(), "ReportDateRangeEditDialog");
                    }
                    break;
                case Accounts:
                    List<Account> accounts = mDatabase.getAccountDao().all();
                    boolean[] checked = new boolean[accounts.size()];
                    String[] titles = new String[accounts.size()];
                    int[] ids = configuration.getAccounts();
                    List<Integer> accountIds = new ArrayList<>();
                    for (int i = 0; i < accounts.size(); ++i) {
                        titles[i] = accounts.get(i).getName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            accountIds.add(id);
                        }
                    }
                    for (int i = 0; i < accounts.size(); ++i) {
                        checked[i] = accountIds.isEmpty() || accountIds.contains(accounts.get(i).getId());
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> items = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < accounts.size(); ++j) {
                                    if (checked[j]) {
                                        items.add(accounts.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[items.size()];
                                    for (int j = 0; j < items.size(); ++j) {
                                        newIds[j] = items.get(j);
                                    }
                                }
                                configuration.setAccounts(newIds);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case SingleAccount:
                    accounts = mDatabase.getAccountDao().all();
                    titles = new String[accounts.size()];
                    int index = 0;
                    int accountId = configuration.getAccountId();
                    if (accountId <= 0) {
                        accountId = mDatabase.getAccountDao().first().getId();
                    }
                    for (int i = 0; i < accounts.size(); ++i) {
                        titles[i] = accounts.get(i).getName();
                        if (accounts.get(i).getId() == accountId) {
                            index = i;
                        }
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(titles, index, (dialogInterface, what) -> {
                                Account selectedAccount = accounts.get(what);
                                configuration.setAccountId(selectedAccount.getId());
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case Categories:
                    List<Category> categories = mDatabase.getCategoryDao().all();
                    checked = new boolean[categories.size() + 1];
                    titles = new String[categories.size() + 1];
                    ids = configuration.getCategories();
                    boolean includeEmpty = configuration.considerEmptyCategory();
                    List<Integer> categoryIds = new ArrayList<>();
                    titles[0] = getString(R.string.report_settings_categories_include_empty_category);
                    for (int i = 0; i < categories.size(); ++i) {
                        titles[i + 1] = categories.get(i).getFullName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            categoryIds.add(id);
                        }
                    }
                    checked[0] = includeEmpty;
                    for (int i = 0; i < categories.size(); ++i) {
                        checked[i + 1] = categoryIds.isEmpty() || categoryIds.contains(categories.get(i).getId());
                    }
                    if (includeEmpty) {
                        categoryIds.add(null);
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> localItems = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < categories.size(); ++j) {
                                    if (checked[j + 1]) {
                                        localItems.add(categories.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[localItems.size()];
                                    for (int j = 0; j < localItems.size(); ++j) {
                                        newIds[j] = localItems.get(j);
                                    }
                                }
                                configuration.setCategories(newIds);
                                configuration.setConsiderEmptyCategory(checked[0]);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case Projects:
                    List<Project> projects = mDatabase.getProjectDao().all();
                    checked = new boolean[projects.size() + 1];
                    titles = new String[projects.size() + 1];
                    ids = configuration.getProjects();
                    includeEmpty = configuration.considerEmptyProject();
                    ArrayList<Integer> projectIds = new ArrayList<>();
                    titles[0] = getString(R.string.report_settings_projects_include_empty_project);
                    for (int i = 0; i < projects.size(); ++i) {
                        titles[i + 1] = projects.get(i).getFullName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            projectIds.add(id);
                        }
                    }
                    checked[0] = includeEmpty;
                    for (int i = 0; i < projects.size(); ++i) {
                        checked[i + 1] = projectIds.isEmpty() || projectIds.contains(projects.get(i).getId());
                    }
                    if (includeEmpty) {
                        projectIds.add(null);
                    }

                    if (getActivity() != null) {
                        mCompositeDisposable.add(ProjectsSelectionDialogFragment.select(
                                getActivity().getSupportFragmentManager())
                                .subscribe());
                    }

//                    new AlertDialog.Builder(getActivity())
//                            .setTitle(mTitle.getText())
//                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
//                            .setNegativeButton(R.string.dialog_cancel, null)
//                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
//                                List<Integer> localItems = new ArrayList<>();
//                                boolean all = true;
//                                for (int j = 0; j < projects.size(); ++j) {
//                                    if (checked[j + 1]) {
//                                        localItems.add(projects.get(j).getId());
//                                    } else {
//                                        all = false;
//                                    }
//                                }
//                                int[] newIds = null;
//                                if (!all) {
//                                    newIds = new int[localItems.size()];
//                                    for (int j = 0; j < localItems.size(); ++j) {
//                                        newIds[j] = localItems.get(j);
//                                    }
//                                }
//                                configuration.setProjects(newIds);
//                                configuration.setConsiderEmptyProject(checked[0]);
//                                dialogInterface.dismiss();
//                                refresh();
//                            }))
//                            .show();
                    break;
                case Receivers:
                    List<Receiver> receivers = mDatabase.getReceiverDao().all();
                    checked = new boolean[receivers.size() + 1];
                    titles = new String[receivers.size() + 1];
                    ids = configuration.getReceivers();
                    includeEmpty = configuration.considerEmptyReceiver();
                    List<Integer> receiverIds = new ArrayList<>();
                    titles[0] = getString(R.string.report_settings_receivers_include_empty_receiver);
                    for (int i = 0; i < receivers.size(); ++i) {
                        titles[i + 1] = receivers.get(i).getName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            receiverIds.add(id);
                        }
                    }
                    checked[0] = includeEmpty;
                    for (int i = 0; i < receivers.size(); ++i) {
                        checked[i + 1] = receiverIds.isEmpty() || receiverIds.contains(receivers.get(i).getId());
                    }
                    if (includeEmpty) {
                        receiverIds.add(null);
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> localItems = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < receivers.size(); ++j) {
                                    if (checked[j + 1]) {
                                        localItems.add(receivers.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[localItems.size()];
                                    for (int j = 0; j < localItems.size(); ++j) {
                                        newIds[j] = localItems.get(j);
                                    }
                                }
                                configuration.setReceivers(newIds);
                                configuration.setConsiderEmptyReceiver(checked[0]);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case AtLeastOneProject:
                    break;
                case IncomeCategories:
                    categories = mDatabase.getCategoryDao().allIncome();
                    checked = new boolean[categories.size()];
                    titles = new String[categories.size()];
                    ids = configuration.getCategories();
                    categoryIds = new ArrayList<>();
                    for (int i = 0; i < categories.size(); ++i) {
                        titles[i] = categories.get(i).getFullName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            categoryIds.add(id);
                        }
                    }
                    for (int i = 0; i < categories.size(); ++i) {
                        checked[i] = categoryIds.isEmpty() || categoryIds.contains(categories.get(i).getId());
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> localItems = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < categories.size(); ++j) {
                                    if (checked[j]) {
                                        localItems.add(categories.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[localItems.size()];
                                    for (int j = 0; j < localItems.size(); ++j) {
                                        newIds[j] = localItems.get(j);
                                    }
                                }
                                configuration.setCategories(newIds);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case ExpenseCategories:
                    categories = mDatabase.getCategoryDao().allExpense();
                    checked = new boolean[categories.size()];
                    titles = new String[categories.size()];
                    ids = configuration.getCategories();
                    categoryIds = new ArrayList<>();
                    for (int i = 0; i < categories.size(); ++i) {
                        titles[i] = categories.get(i).getFullName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            categoryIds.add(id);
                        }
                    }
                    for (int i = 0; i < categories.size(); ++i) {
                        checked[i] = categoryIds.isEmpty() || categoryIds.contains(categories.get(i).getId());
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> localItems = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < categories.size(); ++j) {
                                    if (checked[j]) {
                                        localItems.add(categories.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[localItems.size()];
                                    for (int j = 0; j < localItems.size(); ++j) {
                                        newIds[j] = localItems.get(j);
                                    }
                                }
                                configuration.setCategories(newIds);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case TransactionConfirmStatus:
                    CharSequence[] items = new CharSequence[3];
                    items[0] = getString(R.string.report_settings_transaction_confirmation_status_any_transaction);
                    items[1] = getString(R.string.report_settings_transaction_confirmation_status_confirmed_transactions);
                    items[2] = getString(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(items, configuration.confirmation().ordinal(), (dialogInterface, what) -> {
                                configuration.setConfirmStatus(ConfirmStatus.values()[what]);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case ReportCurrency:
                    List<Currency> currencies = mDatabase.getCurrencyDao().getAll();
                    titles = new String[currencies.size()];
                    index = -1;
                    int currentId = configuration.getCurrencyId();
                    for (int i = 0; i < currencies.size(); ++i) {
                        titles[i] = String.format("%s, %s", currencies.get(i).getName(), currencies.get(i).getSuffix());
                        if (currencies.get(i).getId() == currentId || (currentId == -1 && currencies.get(i).isMain())) {
                            index = i;
                        }
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(titles, index, (dialogInterface, what) -> {
                                Currency selectedCurrency = currencies.get(what);
                                configuration.setCurrencyId(selectedCurrency.getId());
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case ReportFrequency:
                    items = new CharSequence[4];
                    items[0] = getString(R.string.report_settings_report_frequency_day);
                    items[1] = getString(R.string.report_settings_report_frequency_week);
                    items[2] = getString(R.string.report_settings_report_frequency_month);
                    items[3] = getString(R.string.report_settings_report_frequency_year);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(items, mViewModel.getFrequency().ordinal(), (dialogInterface, what) -> {
                                configuration.setReportFrequency(ReportFrequency.values()[what]);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case AtLeastOneReceiver:
                case SplitsCategories:
                    items = new CharSequence[2];
                    items[0] = getString(R.string.report_settings_split_categories_false);
                    items[1] = getString(R.string.report_settings_split_categories_true);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(items, configuration.splitCategories() ? 1 : 0, (dialogInterface, what) -> {
                                configuration.setSplitCategories(what == 1);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case SeveralCategories:
                    categories = mDatabase.getCategoryDao().all();
                    checked = new boolean[categories.size()];
                    titles = new String[categories.size()];
                    ids = configuration.getCategories();
                    categoryIds = new ArrayList<>();
                    for (int i = 0; i < categories.size(); ++i) {
                        titles[i] = categories.get(i).getFullName();
                    }
                    if (ids != null) {
                        for (int id : ids) {
                            categoryIds.add(id);
                        }
                    }
                    for (int i = 0; i < categories.size(); ++i) {
                        checked[i] = categoryIds.isEmpty() || categoryIds.contains(categories.get(i).getId());
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setMultiChoiceItems(titles, checked, (dialogInterface, idx, state) -> checked[idx] = state)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.dialog_ok, ((dialogInterface, i) -> {
                                List<Integer> localItems = new ArrayList<>();
                                boolean all = true;
                                for (int j = 0; j < categories.size(); ++j) {
                                    if (checked[j]) {
                                        localItems.add(categories.get(j).getId());
                                    } else {
                                        all = false;
                                    }
                                }
                                int[] newIds = null;
                                if (!all) {
                                    newIds = new int[localItems.size()];
                                    for (int j = 0; j < localItems.size(); ++j) {
                                        newIds[j] = localItems.get(j);
                                    }
                                }
                                configuration.setCategories(newIds);
                                dialogInterface.dismiss();
                                refresh();
                            }))
                            .show();
                    break;
                case IncludeSubcategories:
                    items = new CharSequence[2];
                    items[0] = getString(R.string.report_settings_include_subcategories_false);
                    items[1] = getString(R.string.report_settings_include_subcategories_true);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(mTitle.getText())
                            .setSingleChoiceItems(items, configuration.includeSubcategories() ? 1 : 0, (dialogInterface, what) -> {
                                configuration.setIncludeSubcategories(what == 1);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
            }
        }

        private void refresh() {
            ReportSettings[] settings = mViewModel.GetReportSettings();
            for (int i = 0; i < settings.length; ++i) {
                if (settings[i] == mReportSettings && mRecyclerView.getAdapter() != null) {
                    mRecyclerView.getAdapter().notifyItemChanged(i);
                    break;
                }
            }
        }
    }

    private class ReportSettingsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private ReportSettings[] mItems;

        private ReportSettingsAdapter(ReportSettings[] items) {
            mItems = items;
        }

        @Override
        public int getItemCount() {
            return mItems.length;
        }

        @Override
        public int getItemViewType(int position) {
            return mItems[position].getInt();
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ((ReportSettingsHolder) holder).bind(mItems[position]);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReportSettingsHolder(layoutInflater, parent);
        }
    }

}
