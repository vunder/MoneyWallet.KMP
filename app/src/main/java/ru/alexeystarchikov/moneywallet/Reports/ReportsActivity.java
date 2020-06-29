package ru.alexeystarchikov.moneywallet.Reports;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MenuItem;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.FragmentActivityBase;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReportsActivity extends FragmentActivityBase {
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private boolean recreate = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        recreate = savedInstanceState != null;
        setTitle(R.string.title_activity_reports);
        setContentView(R.layout.activity_reports);

        ((App) getApplication()).getAppComponent().inject(this);
        ReportsViewModel viewModel = new ViewModelProvider(this, mViewModelFactory).get(ReportsViewModel.class);

        viewModel.getSelectedReport().observe(this, presenter -> {
            if (presenter != null) {
                CustomReportViewModel vm = new ViewModelProvider(this, mViewModelFactory).get(presenter.ReportType);
                vm.setPresenter(presenter, this, !recreate);

                if (!recreate) {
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
                recreate = false;
            }
        });

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            List<Fragment> fragments = getSupportFragmentManager().getFragments();
            if (!fragments.isEmpty() &&
                    fragments.get(fragments.size() - 1).getClass() == ReportsListFragment.class &&
                    getSupportActionBar() != null) {
                //Restoring title after custom report
                getSupportActionBar().setTitle(R.string.title_activity_reports);
            }
        });
        if (getSupportFragmentManager().getFragments().isEmpty()) {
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
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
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

    @Override
    public void onBackPressed() {
        FragmentManager fm = getSupportFragmentManager();
        Fragment fragment = fm.findFragmentById(R.id.fragment_container);
        if (fragment instanceof OnBackPressed) {
            if (((OnBackPressed) fragment).onBackPressed()) {
                super.onBackPressed();
            }
        } else {
            super.onBackPressed();
        }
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
