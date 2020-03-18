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

import com.daimajia.numberprogressbar.NumberProgressBar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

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
    ViewModelProvider.Factory mViewModelFactory;
    @Inject
    MoneyWalletDatabase mDatabase;
    private CustomReportViewModel viewModel;
    private Unbinder mUnbinder;
    @BindView(R.id.progressBar)
    NumberProgressBar mProgressBar;
    @BindView(R.id.report_selection)
    BottomNavigationView navigationBar;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(presenter.ReportType);
                viewModel.setPresenter(presenter, getActivity());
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
        mUnbinder = ButterKnife.bind(this, view);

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
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE);
            int id = prefs.getInt("id", 0);
            for (int i = 0; i < menu.size(); ++i) {
                MenuItem menuItem = menu.getItem(i);
                if (menuItem.isVisible() && (menuItem.getItemId() == id || id == 0)) {
                    menuItem.setChecked(true);
                    changeCurrentView(menuItem.getItemId());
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
                mProgressBar.setVisibility(View.VISIBLE);
                mProgressBar.setProgress(progress);
            } else {
                mProgressBar.setVisibility(View.INVISIBLE);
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
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }
        super.onDestroy();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_report, menu);
    }

    @Override
    public boolean onBackPressed() {
        return true;
    }

    private void changeCurrentView(int id) {
        if (isCurrentView(id)) {
            return;
        }
        if (getContext() != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE);
            prefs.edit().putInt("id", id).apply();
        }

        Fragment fragment = null;
        switch (id) {
            case R.id.report_view_line:
                fragment = new ReportViewLineFragment();
                break;
            case R.id.report_view_bar:
                fragment = new ReportViewBarFragment();
                break;
            case R.id.report_view_pie:
                fragment = new ReportViewPieFragment();
                break;
            case R.id.report_view_list:
                fragment = new ReportViewListFragment();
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
                    (id == R.id.report_view_line && fragment instanceof ReportViewLineFragment) ||
                    (id == R.id.report_view_pie && fragment instanceof ReportViewPieFragment);
        }
        return true;
    }
}
