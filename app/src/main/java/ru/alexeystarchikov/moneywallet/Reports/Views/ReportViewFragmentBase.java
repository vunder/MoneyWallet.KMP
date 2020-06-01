package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class ReportViewFragmentBase extends Fragment {
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @Inject
    MoneyWalletDatabase database;

    protected CustomReportViewModel viewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(presenter.ReportType);
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                viewModel.setPresenter(presenter, getActivity(), preserveDecimals);
            }
            if (viewModel == null) {
                getActivity().onBackPressed();
            }
        }
    }

    int getTextColor(Context context) {
        int currentNightMode = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return getColor(context, currentNightMode == Configuration.UI_MODE_NIGHT_YES ? android.R.color.primary_text_dark : android.R.color.primary_text_light);
//        switch (currentNightMode) {
//            case Configuration.UI_MODE_NIGHT_NO:
//                // Night mode is not active, we're in day time
//            case Configuration.UI_MODE_NIGHT_YES:
//                // Night mode is active, we're at night!
//            case Configuration.UI_MODE_NIGHT_UNDEFINED:
//                // We don't know what mode we're in, assume notnight
//        }
    }
}
