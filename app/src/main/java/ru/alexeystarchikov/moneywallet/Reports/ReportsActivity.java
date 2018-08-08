package ru.alexeystarchikov.moneywallet.Reports;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentTransaction;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;

import javax.inject.Inject;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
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
        setContentView(R.layout.activity_reports);

        ((App)getApplication()).getAppComponent().inject(this);
        ReportsViewModel viewModel = ViewModelProviders.of(this, mViewModelFactory).get(ReportsViewModel.class);

        if (getSupportFragmentManager().getFragments().isEmpty()) {
            getSupportFragmentManager().addOnBackStackChangedListener(() -> {
                if (!getSupportFragmentManager().getFragments().isEmpty() &&
                        getSupportFragmentManager().getFragments().get(0).getClass() == ReportsListFragment.class) {
                    //Restoring title after custom report
                    getSupportActionBar().setTitle(R.string.title_activity_reports);
                }
            });
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container, ReportsListFragment.newInstance())
                    .commit();
        }

        viewModel.getSelectedReport().observe(this, presenter -> {
            if (presenter != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                        .replace(R.id.fragment_container, ReportViewFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
                        .addToBackStack(presenter.ReportType.getSimpleName() + "." + presenter.ConfigName)
                        .commit();
            }
        });
    }

    @Override
    protected void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        if (item.getItemId() == R.id.menu_report_settings) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                    .replace(R.id.fragment_container, ReportSettingsFragment.newInstance())
                    .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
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

}
