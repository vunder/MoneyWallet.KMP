package ru.alexeystarchikov.moneywallet.Reports;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.R;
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

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
        ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                .get(ReportsViewModel.class);
        ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
        if (presenter != null) {
            mViewModel = (CustomReportViewModel) ViewModelProviders.of(getActivity(), mViewModelFactory)
                    .get(presenter.ReportType);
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

        super.onDestroyView();
    }

    private void updateUI() {
        ReportSettingsAdapter adapter = new ReportSettingsAdapter(mViewModel.GetReportSettings());
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setAdapter(adapter);
    }

    private class ReportSettingsHolder extends RecyclerView.ViewHolder {

        private TextView mTitle;
        private TextView mValue;

        private ReportSettingsHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_settings, parent, false));

            mTitle = itemView.findViewById(R.id.settings_title);
            mValue = itemView.findViewById(R.id.settings_value);
        }

        private void bind(ReportSettings reportSettings) {
            switch (reportSettings) {
                case Dates:
                    mTitle.setText(R.string.report_settings_dates);
                    break;
                case Accounts:
                    mTitle.setText(R.string.report_settings_accounts);
                    break;
                case SingleAccount:
                    mTitle.setText(R.string.report_settings_single_account);
                    break;
                case Categories:
                    mTitle.setText(R.string.report_settings_categories);
                    break;
                case Projects:
                    mTitle.setText(R.string.report_settings_projects);
                    break;
                case Receivers:
                    mTitle.setText(R.string.report_settings_receivers);
                    break;
                case AtLeastOneProject:
                    mTitle.setText(R.string.report_settings_at_least_one_project);
                    break;
                case IncomeCategories:
                    mTitle.setText(R.string.report_settings_income_categories);
                    break;
                case ExpenseCategories:
                    mTitle.setText(R.string.report_settings_expense_categories);
                    break;
                case TransactionConfirmStatus:
                    mTitle.setText(R.string.report_settings_transaction_confirmation_status);
                    break;
                case ReportCurrency:
                    mTitle.setText(R.string.report_settings_report_currency);
                    break;
                case ReportFrequency:
                    mTitle.setText(R.string.report_settings_report_frequency);
                    break;
                case AtLeastOneReceiver:
                    mTitle.setText(R.string.report_settings_at_least_one_receiver);
                    break;
                case ExpandCategories:
                    mTitle.setText(R.string.report_settings_expand_categories);
                    break;
                case SeveralCategories:
                    mTitle.setText(R.string.report_settings_several_categories);
                    break;
                case IncludeSubcategories:
                    mTitle.setText(R.string.report_settings_include_subcategories);
                    break;
            }
            mValue.setText(reportSettings.toString());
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
