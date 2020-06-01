package ru.alexeystarchikov.moneywallet.Reports;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportBarView;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportLineView;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewBarFragment;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewLineFragment;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewListFragment;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewPieFragment;
import ru.alexeystarchikov.moneywallet.Reports.Views.ReportViewTransactionsFragment;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ReportViewFragment extends Fragment implements OnBackPressed {

    private static final String PrefsName = "ReportPrefs";

    public static ReportViewFragment newInstance() {
        ReportViewFragment fragment = new ReportViewFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public ReportViewFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @Inject
    MoneyWalletDatabase database;
    private CustomReportViewModel viewModel;
    private Unbinder unbinder;
    @BindView(R.id.progressBar)
    ProgressBar progressBar;
    @BindView(R.id.report_selection)
    BottomNavigationView navigationBar;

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_report_view, container, false);
        unbinder = ButterKnife.bind(this, view);

        if (viewModel == null) {
            return view;
        }

        int count = 0;
        if (viewModel.hasLineView()) {
            ++count;
        }
        if (viewModel.hasBarView()) {
            ++count;
        }
        if (viewModel.hasPieView()) {
            ++count;
        }
        if (viewModel.hasListView()) {
            ++count;
        }
        if (count <= 1) {
            navigationBar.setVisibility(View.GONE);
        } else {
            navigationBar.setOnNavigationItemSelectedListener(menuItem -> {
                changeCurrentView(menuItem.getItemId());
                return true;
            });
        }

        Menu menu = navigationBar.getMenu();
        menu.findItem(R.id.report_view_line).setVisible(viewModel.hasLineView());
        menu.findItem(R.id.report_view_bar).setVisible(viewModel.hasBarView());
        menu.findItem(R.id.report_view_pie).setVisible(viewModel.hasPieView());
        menu.findItem(R.id.report_view_list).setVisible(viewModel.hasListView());
        FragmentActivity activity = getActivity();
        if (activity != null) {
            SharedPreferences prefs = activity.getSharedPreferences(PrefsName, Context.MODE_PRIVATE);
            int id = prefs.getInt("id", 0);
            for (int i = 0; i < menu.size(); ++i) {
                MenuItem menuItem = menu.getItem(i);
                if (menuItem.isVisible() && (menuItem.getItemId() == id || id == 0)) {
                    menuItem.setChecked(true);
                    changeCurrentView(menuItem.getItemId(), true);
                    break;
                }
            }
        }

        viewModel.refresh();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.reportTitle().observe(getViewLifecycleOwner(), title ->
        {
            if (getActivity() != null) {
                ActionBar actionBar = ((ReportsActivity) getActivity()).getSupportActionBar();
                if (actionBar != null) {
                    actionBar.setTitle(title);
                }
            }
        });
        viewModel.progress().observe(getViewLifecycleOwner(), progress -> {
            if (progress != null && progress > 0) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setProgress(progress);
            } else {
                progressBar.setVisibility(View.INVISIBLE);
            }
        });
        viewModel.selectedChartItem().observe(getViewLifecycleOwner(), chartItem -> {
            if (getActivity() != null) {
                FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
                fragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.report_view_container, new ReportViewTransactionsFragment(), "reportView")
                        .addToBackStack("transactions")
                        .commit();
            }
        });
    }

    @Override
    public void onDestroy() {
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE);
            prefs.edit().clear().apply();
        }
        if (unbinder != null) {
            unbinder.unbind();
        }
        super.onDestroy();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_report, menu);
    }

    private void changeCurrentView(int id) {
        changeCurrentView(id, false);
    }

    private void changeCurrentView(int id, boolean override) {
        if (!override && isCurrentView(id)) {
            return;
        }
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE);
            prefs.edit().putInt("id", id).apply();
        }

        Fragment fragment = null;
        String prefix = viewModel.getClass().getName().replace("ReportViewModel", "").replace(".ViewModels.", ".Views.");
        switch (id) {
            case R.id.report_view_line:
                try {
                    Class<? extends Fragment> klass = Class.forName(prefix + ReportViewLineFragment.class.getSimpleName()).asSubclass(Fragment.class);
                    fragment = klass.newInstance();
                } catch (Exception e) {
                    fragment = new ReportViewLineFragment();
                }
                break;
            case R.id.report_view_bar:
                try {
                    Class<? extends Fragment> klass = Class.forName(prefix + ReportViewBarFragment.class.getSimpleName()).asSubclass(Fragment.class);
                    fragment = klass.newInstance();
                } catch (Exception e) {
                    fragment = new ReportViewBarFragment();
                }
                break;
            case R.id.report_view_pie:
                try {
                    Class<? extends Fragment> klass = Class.forName(prefix + ReportViewPieFragment.class.getSimpleName()).asSubclass(Fragment.class);
                    fragment = klass.newInstance();
                } catch (Exception e) {
                    fragment = new ReportViewPieFragment();
                }
                break;
            case R.id.report_view_list:
                try {
                    Class<? extends Fragment> klass = Class.forName(prefix + ReportViewListFragment.class.getSimpleName()).asSubclass(Fragment.class);
                    fragment = klass.newInstance();
                } catch (Exception e) {
                    fragment = new ReportViewListFragment();
                }
                break;
        }

        if (fragment != null && getActivity() != null) {
            FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
            Fragment currentFragment = fragmentManager.findFragmentByTag("reportView");
            if (currentFragment instanceof ReportViewTransactionsFragment) {
                fragmentManager.popBackStack();
            }
            fragmentManager
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .replace(R.id.report_view_container, fragment, "reportView")
                    .commit();
        }
    }

    private boolean isCurrentView(int id) {
        if (getActivity() != null) {
            FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
            Fragment fragment = fragmentManager.findFragmentByTag("reportView");
            return (id == R.id.report_view_list && fragment instanceof ReportViewListFragment) ||
                    (id == R.id.report_view_line && fragment instanceof ReportLineView) ||
                    (id == R.id.report_view_bar && fragment instanceof ReportBarView) ||
                    (id == R.id.report_view_pie && fragment instanceof ReportViewPieFragment);
        }
        return true;
    }

    @Override
    public boolean onBackPressed() {
        if (getActivity() != null) {
            FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
            if (fragmentManager.getBackStackEntryCount() < 2) {
                // When going back from non-transactions view, we need to remove report-view fragment.
                // Otherwise initial report-view set will not work since fragment would exists and
                // IsCurrentView would always return true
                Fragment fragment = fragmentManager.findFragmentByTag("reportView");
                if (fragment != null) {
                    fragmentManager.beginTransaction().remove(fragment).commit();
                }
            }
        }
        return true;
    }
}
