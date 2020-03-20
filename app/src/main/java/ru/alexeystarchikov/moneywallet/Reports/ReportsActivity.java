package ru.alexeystarchikov.moneywallet.Reports;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MenuItem;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;

public class ReportsActivity extends AppCompatActivity {

    @Override
    protected void onResume() {
        super.onResume();

        PermissionsHelper.requestPermissions(this);
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle(R.string.title_activity_reports);
        }

        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        setContentView(R.layout.activity_reports);

        ((App) getApplication()).getAppComponent().inject(this);
        ReportsViewModel viewModel = new ViewModelProvider(this, mViewModelFactory).get(ReportsViewModel.class);

        viewModel.getSelectedReport().observe(this, presenter -> {
            if (presenter != null) {
                CustomReportViewModel vm = new ViewModelProvider(this, mViewModelFactory).get(presenter.ReportType);
                vm.setPresenter(presenter, this, true);

                if (findViewById(R.id.fragment_container) != null) {
                    getSupportFragmentManager()
                            .beginTransaction()
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                            .replace(R.id.fragment_container, ReportViewFragment.newInstance())
                            .addToBackStack(presenter.ReportType.getSimpleName() + "." + presenter.ConfigName)
                            .commit();
                } else {
                    getSupportFragmentManager()
                            .beginTransaction()
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                            .replace(R.id.report_settings_layout, ReportSettingsFragment.newInstance())
                            .commit();
                    getSupportFragmentManager()
                            .beginTransaction()
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                            .replace(R.id.report_chart_layout, ReportViewFragment.newInstance())
                            .commit();
                }
            }
        });

        if (getSupportFragmentManager().getFragments().isEmpty()) {
            getSupportFragmentManager().addOnBackStackChangedListener(() -> {
                if (!getSupportFragmentManager().getFragments().isEmpty() &&
                        getSupportFragmentManager().getFragments().get(0).getClass() == ReportsListFragment.class) {
                    //Restoring title after custom report
                    getSupportActionBar().setTitle(R.string.title_activity_reports);
                }
            });
            if (findViewById(R.id.fragment_container) != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, ReportsListFragment.newInstance())
                        .commit();
            } else {
                viewModel.getReports().observe(this, reports -> viewModel.selectReport(reports.get(0)));
            }
        }
    }

    @Override
    protected void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (canGoBack()) {
                onBackPressed();
            }
            return true;
        }
        if (item.getItemId() == R.id.menu_report_settings) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .replace(R.id.fragment_container, ReportSettingsFragment.newInstance())
                    .addToBackStack("reportSettings")
                    .commit();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        //Passing activity result to fragment
        FragmentManager fm = getSupportFragmentManager();
        Fragment fragment = fm.findFragmentById(R.id.fragment_container);
        if (fragment != null) {
            fragment.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (!canGoBack()) {
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private boolean canGoBack() {
        FragmentManager fm = getSupportFragmentManager();

        Fragment fragment = fm.getFragments().get(0);
        if (fragment instanceof OnBackPressed) {
            return ((OnBackPressed) fragment).onBackPressed();
        }
        return true;
    }

}
