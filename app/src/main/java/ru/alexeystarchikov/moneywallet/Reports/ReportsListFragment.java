package ru.alexeystarchikov.moneywallet.Reports;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.brandongogetap.stickyheaders.exposed.StickyHeader;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReportsListFragment extends Fragment {

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private ReportsViewModel mViewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
        mViewModel = ViewModelProviders.of(this, mViewModelFactory).get(ReportsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_scheduled_transactions, container, false);

        return view;
    }

    private class CustomReportItem {
        boolean IsHeader;
    }

    private class ReportGroup extends CustomReportItem
            implements StickyHeader {
        private String GroupTitle;

        private ReportGroup(String title) {
            GroupTitle = title;
            IsHeader = true;
        }
    }

    private class ReportItem extends CustomReportItem {
        private ReportPresenter mPresenter;

        private ReportItem(ReportPresenter presenter) {
            mPresenter = presenter;
        }
    }

    private class ReportItemHolder extends RecyclerView.ViewHolder {

        private ReportItemHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));
        }

        private void bind(ReportPresenter presenter) {
        }
    }

    private class ReportGroupHolder extends RecyclerView.ViewHolder {

        private TextView mTitle;

        private ReportGroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));
        }

        private void bind(boolean isCustomReport) {

        }

    }

}
