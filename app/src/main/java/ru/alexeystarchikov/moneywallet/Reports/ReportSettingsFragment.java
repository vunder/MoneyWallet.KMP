package ru.alexeystarchikov.moneywallet.Reports;

import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.AccountsSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.CategoriesSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.NewCustomReportDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.ProjectsSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.ReceiversSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.ReportDateRangeDialogFragment;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.TagsSelectionDialogFragment;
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

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @Inject
    MoneyWalletDatabase database;
    private CustomReportViewModel viewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(activity, viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(activity, viewModelFactory).get(presenter.ReportType);
            }
        }
        setHasOptionsMenu(true);
    }

    private Unbinder unbinder;
    private Menu optionsMenu;

    @BindView(R.id.report_settings_recycler_view)
    RecyclerView recyclerView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_settings, container, false);

        unbinder = ButterKnife.bind(this, view);
        updateUI();

        return view;
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.menu_report_settings, menu);
        optionsMenu = menu;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        switch (item.getItemId()) {
            case R.id.save_new_report:
                if (getActivity() != null) {
                    NewCustomReportDialogFragment.createCustomReport(getActivity().getSupportFragmentManager())
                            .doOnSuccess(presenter -> {
                                viewModel.saveNewReport(getActivity(), presenter);
                                new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class).addCustomReport(viewModel.getPresenter());
                                updateMenu();
                            })
                            .subscribe();
                }
                return true;
            case R.id.replace_existing_report:
                if (getContext() != null) {
                    viewModel.saveCurrentConfiguration(getContext());
                    updateMenu();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();

        super.onDestroyView();
    }

    private void updateUI() {
        if (viewModel != null) {
            ReportSettingsAdapter adapter = new ReportSettingsAdapter(viewModel.GetReportSettings());
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            recyclerView.setAdapter(adapter);
        }
    }

    private void updateMenu() {
        optionsMenu.findItem(R.id.save_new_report).setEnabled(viewModel.getConfiguration().changed());
        optionsMenu.findItem(R.id.replace_existing_report).setEnabled(viewModel.getConfiguration().changed());
    }

    private class ReportSettingsHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private ReportSettings mReportSettings;
        private TextView titleTextView;
        private TextView valueTextView;

        private ReportSettingsHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_settings, parent, false));

            titleTextView = itemView.findViewById(R.id.settings_title);
            valueTextView = itemView.findViewById(R.id.settings_value);
            itemView.setOnClickListener(this);
        }

        private void bind(ReportSettings reportSettings) {
            mReportSettings = reportSettings;
            ReportConfiguration configuration = viewModel.getConfiguration();
            switch (mReportSettings) {
                case Dates:
                    titleTextView.setText(R.string.report_settings_dates);
                    ReportDateRange dateRange = viewModel.getDateRange();
                    switch (dateRange) {
                        case Months1:
                            valueTextView.setText(R.string.report_settings_dates_month1);
                            break;
                        case PrevMonth:
                            valueTextView.setText(R.string.report_settings_dates_prev_month);
                            break;
                        case Months3:
                            valueTextView.setText(R.string.report_settings_dates_months3);
                            break;
                        case HalfYear:
                            valueTextView.setText(R.string.report_settings_dates_half_year);
                            break;
                        case Year:
                            valueTextView.setText(R.string.report_settings_dates_year);
                            break;
                        case AllTheTime:
                            valueTextView.setText(R.string.report_settings_dates_all_the_time);
                            break;
                        default:
                            Date[] dates = new Date[2];
                            configuration.getDateRange(dates, dateRange);
                            DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT);
                            valueTextView.setText(String.format("%s - %s", dateFormat.format(dates[0]), dateFormat.format(dates[1])));
                            break;
                    }
                    break;
                case Accounts:
                    titleTextView.setText(R.string.report_settings_accounts);
                    int[] accounts = configuration.getAccounts();
                    if (accounts == null) {
                        valueTextView.setText(R.string.report_settings_accounts_all_accounts);
                    } else {
                        List<String> names = new ArrayList<>();
                        int i = 0;
                        while (i < accounts.length && names.size() < 3) {
                            Account account = database.getAccountDao().get(accounts[i]);
                            if (account != null) {
                                names.add(account.getName());
                            }
                            ++i;
                        }
                        String value = TextUtils.join(", ", names);
                        if (accounts.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case SingleAccount:
                    titleTextView.setText(R.string.report_settings_single_account);
                    int accountId = configuration.getAccountId();
                    Account account = accountId > 0 ?
                            database.getAccountDao().get(accountId) :
                            database.getAccountDao().first();
                    valueTextView.setText(account.getName());
                    break;
                case Categories:
                    titleTextView.setText(R.string.report_settings_categories);
                    int[] categories = configuration.getCategories();
                    boolean includeEmpty = configuration.considerEmptyCategory();
                    if (categories == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_categories_any_category);
                        } else {
                            valueTextView.setText(R.string.report_settings_categories_all_not_empty_category);
                        }
                    } else {
                        List<String> categoryNames = new ArrayList<>();
                        if (includeEmpty) {
                            categoryNames.add(getString(R.string.report_settings_categories_empty_category));
                        }
                        for (int id : categories) {
                            Category category = database.getCategoryDao().get(id);
                            if (category != null) {
                                categoryNames.add(category.getName());
                            }
                        }
                        int idx = Math.min(2, categoryNames.size() - (includeEmpty ? 1 : 0));
                        idx = Math.max(0, idx);
                        String value = TextUtils.join(", ", categoryNames.subList(0, idx));
                        if (categories.length > Math.min((includeEmpty ? 2 : 3), categories.length)) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case Projects:
                    titleTextView.setText(R.string.report_settings_projects);
                    int[] projects = configuration.getProjects();
                    includeEmpty = configuration.considerEmptyProject();
                    if (projects == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_projects_any_project);
                        } else {
                            valueTextView.setText(R.string.report_settings_projects_all_not_empty_project);
                        }
                    } else {
                        List<String> projectNames = new ArrayList<>();
                        if (includeEmpty) {
                            projectNames.add(getString(R.string.report_settings_projects_empty_project));
                        }
                        for (int id : projects) {
                            projectNames.add(database.getProjectDao().get(id).getName());
                        }
                        int idx = Math.min(2, projectNames.size() - (includeEmpty ? 1 : 0));
                        idx = Math.max(0, idx);
                        String value = TextUtils.join(", ", projectNames.subList(0, idx));
                        if (projects.length > Math.min((includeEmpty ? 2 : 3), projects.length)) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case Receivers:
                    titleTextView.setText(R.string.report_settings_receivers);
                    int[] receivers = configuration.getReceivers();
                    includeEmpty = configuration.considerEmptyReceiver();
                    if (receivers == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_receivers_any_receiver);
                        } else {
                            valueTextView.setText(R.string.report_settings_receivers_all_not_empty_receiver);
                        }
                    } else {
                        List<String> receiverNames = new ArrayList<>();
                        if (includeEmpty) {
                            receiverNames.add(getString(R.string.report_settings_receivers_empty_receiver));
                        }
                        for (int id : receivers) {
                            receiverNames.add(database.getReceiverDao().get(id).getName());
                        }
                        int idx = Math.min(2, receiverNames.size() - (includeEmpty ? 1 : 0));
                        idx = Math.max(0, idx);
                        String value = TextUtils.join(", ", receiverNames.subList(0, idx));
                        if (receivers.length > Math.min((includeEmpty ? 2 : 3), receivers.length)) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case AtLeastOneProject:
                    titleTextView.setText(R.string.report_settings_at_least_one_project);
                    projects = configuration.getProjects();
                    if (projects == null) {
                        valueTextView.setText(R.string.report_settings_projects_all_not_empty_project);
                    } else {
                        List<String> names = new ArrayList<>();
                        int i = 0;
                        while (i < projects.length && names.size() < 3) {
                            Project project = database.getProjectDao().get(projects[i]);
                            if (project != null) {
                                names.add(project.getName());
                            }
                            ++i;
                        }
                        String value = TextUtils.join(", ", names);
                        if (projects.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case IncomeCategories:
                    titleTextView.setText(R.string.report_settings_income_categories);
                    categories = configuration.getCategories();
                    if (categories == null) {
                        valueTextView.setText(R.string.report_settings_categories_all_income_categories);
                    } else {
                        List<String> names = new ArrayList<>();
                        int i = 0;
                        while (i < categories.length && names.size() < 3) {
                            Category category = database.getCategoryDao().get(categories[i]);
                            if (category != null) {
                                names.add(category.getName());
                            }
                            ++i;
                        }
                        String value = TextUtils.join(", ", names);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case ExpenseCategories:
                    titleTextView.setText(R.string.report_settings_expense_categories);
                    categories = configuration.getCategories();
                    if (categories == null) {
                        valueTextView.setText(R.string.report_settings_categories_all_expense_categories);
                    } else {
                        List<String> names = new ArrayList<>();
                        int i = 0;
                        while (i < categories.length && names.size() < 3) {
                            Category category = database.getCategoryDao().get(categories[i]);
                            if (category != null) {
                                names.add(category.getName());
                            }
                            ++i;
                        }
                        String value = TextUtils.join(", ", names);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case TransactionConfirmStatus:
                    titleTextView.setText(R.string.report_settings_transaction_confirmation_status);
                    switch (configuration.confirmation()) {
                        case AnyTransaction:
                            valueTextView.setText(R.string.report_settings_transaction_confirmation_status_any_transaction);
                            break;
                        case ConfirmedTransactions:
                            valueTextView.setText(R.string.report_settings_transaction_confirmation_status_confirmed_transactions);
                            break;
                        case NotConfirmedTransactions:
                            valueTextView.setText(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions);
                            break;
                    }
                    break;
                case ReportCurrency:
                    titleTextView.setText(R.string.report_settings_report_currency);
                    int currencyId = configuration.getCurrencyId();
                    if (currencyId <= 0 || currencyId == database.getCurrencyDao().getMainCurrency().getId()) {
                        valueTextView.setText(R.string.currency_maincurrency);
                    } else {
                        Currency currency = database.getCurrencyDao().get(currencyId);
                        valueTextView.setText(String.format("%s, %s", currency.getName(), currency.getSuffix()));
                    }
                    break;
                case ReportFrequency:
                    titleTextView.setText(R.string.report_settings_report_frequency);
                    switch (viewModel.getFrequency()) {
                        case Day:
                            valueTextView.setText(R.string.report_settings_report_frequency_day);
                            break;
                        case Week:
                            valueTextView.setText(R.string.report_settings_report_frequency_week);
                            break;
                        case Month:
                            valueTextView.setText(R.string.report_settings_report_frequency_month);
                            break;
                        case Year:
                            valueTextView.setText(R.string.report_settings_report_frequency_year);
                            break;
                    }
                    break;
                case AtLeastOneReceiver:
                    titleTextView.setText(R.string.report_settings_at_least_one_receiver);
                    receivers = configuration.getReceivers();
                    if (receivers == null) {
                        valueTextView.setText(R.string.report_settings_receivers_all_not_empty_receiver);
                    } else {
                        String[] receiverNames = new String[Math.min(receivers.length, 3)];
                        for (int i = 0; i < receiverNames.length; ++i) {
                            receiverNames[i] = database.getReceiverDao().get(receivers[i]).getName();
                        }
                        String value = TextUtils.join(", ", receiverNames);
                        if (receivers.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case SplitCategories:
                    titleTextView.setText(R.string.report_settings_split_categories);
                    valueTextView.setText(
                            configuration.splitCategories() ?
                                    R.string.report_settings_split_categories_true :
                                    R.string.report_settings_split_categories_false
                    );
                    break;
                case SeveralCategories:
                    titleTextView.setText(R.string.report_settings_several_categories);
                    categories = configuration.getCategories();
                    if (categories == null) {
                        List<Category> topCategories = database.getCategoryDao().getTopFrequentCategories(5);
                        if (!topCategories.isEmpty()) {
                            categories = new int[topCategories.size()];
                            for (int i = 0; i < topCategories.size(); ++i) {
                                categories[i] = topCategories.get(i).getId();
                            }
                        }
                    }
                    if (categories == null) {
                        valueTextView.setText("???");
                    } else {
                        String[] categoryNames = new String[Math.min(categories.length, 3)];
                        for (int i = 0; i < categoryNames.length; ++i) {
                            categoryNames[i] = database.getCategoryDao().get(categories[i]).getName();
                        }
                        String value = TextUtils.join(", ", categoryNames);
                        if (categories.length > 3) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case IncludeSubcategories:
                    titleTextView.setText(R.string.report_settings_include_subcategories);
                    valueTextView.setText(viewModel.getConfiguration().includeSubcategories() ?
                            R.string.report_settings_include_subcategories_true :
                            R.string.report_settings_include_subcategories_false);
                    break;
                case SplitProjects:
                    titleTextView.setText(R.string.report_settings_split_projects);
                    valueTextView.setText(
                            configuration.splitCategories() ?
                                    R.string.report_settings_split_projects_true :
                                    R.string.report_settings_split_projects_false
                    );
                    break;
                case Tags:
                    titleTextView.setText(R.string.transaction_editor_field_tags);
                    int[] tags = configuration.getTags();
                    if (tags == null) {
                        valueTextView.setText(configuration.withoutTags()
                                ? R.string.report_settings_tags_with_or_without
                                : R.string.report_settings_tags_with_any_tag_only
                        );
                    } else {
                        List<String> tagNames = new ArrayList<>();
                        boolean withoutTags = configuration.withoutTags();
                        if (withoutTags) {
                            tagNames.add(getString(R.string.report_settings_tags_without_tags_state));
                        }
                        for (int id : tags) {
                            tagNames.add(database.getTagDao().get(id).getName());
                        }
                        int idx = Math.min(2, tagNames.size() - (withoutTags ? 1 : 0));
                        idx = Math.max(0, idx);
                        String value = TextUtils.join(", ", tagNames.subList(0, idx));
                        if (tags.length > Math.min((withoutTags ? 2 : 3), tags.length)) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
                case AtLeastOneTag:
                    titleTextView.setText(R.string.transaction_editor_field_tags);
                    tags = configuration.getTags();
                    if (tags == null) {
                        valueTextView.setText(R.string.report_settings_tags_all_tags);
                    } else {
                        List<String> tagNames = new ArrayList<>();
                        for (int id : tags) {
                            tagNames.add(database.getTagDao().get(id).getName());
                        }
                        int idx = Math.min(3, tagNames.size());
                        String value = TextUtils.join(", ", tagNames.subList(0, idx));
                        if (tags.length > Math.min(3, tags.length)) {
                            value += ", ...";
                        }
                        valueTextView.setText(value);
                    }
                    break;
            }
        }

        @Override
        public void onClick(View view) {
            if (getActivity() == null)
                return;

            ReportConfiguration configuration = viewModel.getConfiguration();
            switch (mReportSettings) {
                case Dates:
                    ReportDateRangeDialogFragment dialog = new ReportDateRangeDialogFragment();
                    dialog.setOnApply(this::refresh);
                    dialog.show(getActivity().getSupportFragmentManager(), "ReportDateRangeEditDialog");
                    break;
                case Accounts:
                    AccountsSelectionDialogFragment
                            .select(getActivity().getSupportFragmentManager())
                            .doOnSuccess(x -> refresh())
                            .subscribe();
                    break;
                case SingleAccount:
                    List<Account> accounts = database.getAccountDao().all();
                    String[] titles = new String[accounts.size()];
                    int index = 0;
                    int accountId = configuration.getAccountId();
                    if (accountId <= 0) {
                        accountId = database.getAccountDao().first().getId();
                    }
                    for (int i = 0; i < accounts.size(); ++i) {
                        titles[i] = accounts.get(i).getName();
                        if (accounts.get(i).getId() == accountId) {
                            index = i;
                        }
                    }
                    new AlertDialog.Builder(getActivity())
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(titles, index, (dialogInterface, what) -> {
                                Account selectedAccount = accounts.get(what);
                                configuration.setAccountId(selectedAccount.getId());
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case Categories:
                case IncomeCategories:
                case ExpenseCategories:
                case SeveralCategories:
                    CategoriesSelectionDialogFragment
                            .select(
                                    getActivity().getSupportFragmentManager(),
                                    mReportSettings,
                                    mReportSettings == ReportSettings.SeveralCategories
                                            ? 5
                                            : null
                            )
                            .doOnSuccess(x -> refresh())
                            .subscribe();
                    break;
                case Projects:
                case AtLeastOneProject:
                    ProjectsSelectionDialogFragment.select(
                            getActivity().getSupportFragmentManager(),
                            mReportSettings == ReportSettings.Projects
                    )
                            .doOnSuccess(x -> refresh())
                            .subscribe();
                    break;
                case Receivers:
                case AtLeastOneReceiver:
                    ReceiversSelectionDialogFragment.select(
                            getActivity().getSupportFragmentManager(),
                            mReportSettings == ReportSettings.Receivers
                    )
                            .doOnSuccess(x -> refresh())
                            .subscribe();
                    break;
                case TransactionConfirmStatus:
                    CharSequence[] items = new CharSequence[3];
                    items[0] = getString(R.string.report_settings_transaction_confirmation_status_any_transaction);
                    items[1] = getString(R.string.report_settings_transaction_confirmation_status_confirmed_transactions);
                    items[2] = getString(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(items, configuration.confirmation().ordinal(), (dialogInterface, what) -> {
                                configuration.setConfirmStatus(ConfirmStatus.values()[what]);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case ReportCurrency:
                    List<Currency> currencies = database.getCurrencyDao().getAll();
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
                            .setTitle(titleTextView.getText())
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
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(items, viewModel.getFrequency().ordinal(), (dialogInterface, what) -> {
                                configuration.setReportFrequency(ReportFrequency.values()[what]);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case SplitCategories:
                    items = new CharSequence[2];
                    items[0] = getString(R.string.report_settings_split_categories_false);
                    items[1] = getString(R.string.report_settings_split_categories_true);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(items, configuration.splitCategories() ? 1 : 0, (dialogInterface, what) -> {
                                configuration.setSplitCategories(what == 1);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case IncludeSubcategories:
                    items = new CharSequence[2];
                    items[0] = getString(R.string.report_settings_include_subcategories_false);
                    items[1] = getString(R.string.report_settings_include_subcategories_true);
                    //Arrays.asList().toArray(new CharSequence[4]);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(items, configuration.includeSubcategories() ? 1 : 0, (dialogInterface, what) -> {
                                configuration.setIncludeSubcategories(what == 1);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case SplitProjects:
                    items = new CharSequence[2];
                    items[0] = getString(R.string.report_settings_split_projects_false);
                    items[1] = getString(R.string.report_settings_split_projects_true);
                    new AlertDialog.Builder(getActivity())
                            .setTitle(titleTextView.getText())
                            .setSingleChoiceItems(items, configuration.splitProjects() ? 1 : 0, (dialogInterface, what) -> {
                                configuration.setSplitProjects(what == 1);
                                dialogInterface.dismiss();
                                refresh();
                            })
                            .show();
                    break;
                case Tags:
                case AtLeastOneTag:
                    TagsSelectionDialogFragment.select(getActivity().getSupportFragmentManager(), mReportSettings == ReportSettings.Tags)
                            .doOnSuccess(x -> refresh())
                            .subscribe();
                    break;
            }
        }

        private void refresh() {
            ReportSettings[] settings = viewModel.GetReportSettings();
            for (int i = 0; i < settings.length; ++i) {
                if (settings[i] == mReportSettings && recyclerView.getAdapter() != null) {
                    recyclerView.getAdapter().notifyItemChanged(i);
                    break;
                }
            }
            updateMenu();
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
