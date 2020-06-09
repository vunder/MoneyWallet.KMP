package ru.alexeystarchikov.moneywallet.Reports;

import android.appwidget.AppWidgetManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidgetConfigureActivity;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class ReportsListFragment extends Fragment {

    public static ReportsListFragment newInstance() {
        ReportsListFragment fragment = new ReportsListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public ReportsListFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @BindView(R.id.reports_recycler_view)
    RecyclerView mReportRecyclerView;
    private ReportsViewModel mViewModel;
    private Unbinder mUnbinder;
    private boolean firstTime;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(ReportsViewModel.class);
        }
        firstTime = true;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_list_reports, container, false);

        mUnbinder = ButterKnife.bind(this, view);
        updateUI();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        ReportAdapter adapter = (ReportAdapter) mReportRecyclerView.getAdapter();
        if (adapter != null) {
            mViewModel.getReports().observe(getViewLifecycleOwner(), adapter::setItems);
        }
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        ReportAdapter adapter = (ReportAdapter) mReportRecyclerView.getAdapter();
        if (adapter == null)
            return super.onContextItemSelected(item);

        int position;
        try {
            position = adapter.getPosition();
        } catch (Exception e) {
            CrashesHelper.logError(e, "ReportsListFragment.onContextItemSelected");
            return super.onContextItemSelected(item);
        }

        if (item.getItemId() == R.id.report_item_menu_delete && getContext() != null) {
            ReportItem reportItem = (ReportItem) adapter.getAdapterData().get(position);
            new AlertDialog.Builder(getContext())
                    .setTitle(R.string.report_delete_title)
                    .setMessage(String.format(getString(R.string.report_delete_message), reportItem.Presenter.Name))
                    .setNegativeButton(R.string.dialog_no, null)
                    .setPositiveButton(R.string.receiver_delete, (d, w) -> mViewModel.deleteCustomReport(reportItem.Presenter))
                    .show();
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    private void updateUI() {
        ReportAdapter adapter = new ReportAdapter(mViewModel.getReports().getValue());
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), adapter);
        layoutManager.elevateHeaders(true);
        mReportRecyclerView.setLayoutManager(layoutManager);
        mReportRecyclerView.setAdapter(adapter);
    }

    private static class CustomReportItem {
        boolean IsHeader;
    }

    private static class ReportGroup extends CustomReportItem
            implements StickyHeader {
        private boolean IsCustom;

        private ReportGroup(boolean isCustom) {
            IsCustom = isCustom;
            IsHeader = true;
        }
    }

    private static class ReportItem extends CustomReportItem {
        private ReportPresenter Presenter;

        private ReportItem(ReportPresenter presenter) {
            Presenter = presenter;
        }
    }

    private class ReportItemHolder extends RecyclerView.ViewHolder implements View.OnClickListener, View.OnCreateContextMenuListener {

        private ReportPresenter mPresenter;
        private TextView mName;
        private TextView mDescription;

        private ReportItemHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report, parent, false));

            mName = itemView.findViewById(R.id.report_name);
            mDescription = itemView.findViewById(R.id.report_description);
            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
        }

        private void bind(ReportPresenter presenter) {
            mPresenter = presenter;
            mName.setText(presenter.Name);
            mDescription.setText(presenter.Description);
        }

        @Override
        public void onClick(View view) {
            mViewModel.selectReport(mPresenter);
        }

        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (!StringUtils.isEmpty(mPresenter.ConfigName) && getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_report_item, contextMenu);
            }
        }
    }

    private class ReportGroupHolder extends RecyclerView.ViewHolder {

        private TextView mTitle;

        private ReportGroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_group, parent, false));

            mTitle = itemView.findViewById(R.id.report_group_title);
        }

        private void bind(boolean isCustomReport) {
            mTitle.setText(getString(
                    isCustomReport
                            ? R.string.reports_group_custom
                            : R.string.reports_group_standard));
        }

    }

    private class ReportAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
            implements StickyHeaderHandler {

        private List<CustomReportItem> mItems = new ArrayList<>();

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        private ReportAdapter(List<ReportPresenter> reports) {
            if (reports != null) {
                setItems(reports);
            }
        }

        private void setItems(List<ReportPresenter> reports) {
            mItems.clear();
            //Adding custom reports
            for (ReportPresenter presenter : reports) {
                if (!StringUtils.isEmpty(presenter.ConfigName)) {
                    mItems.add(new ReportItem(presenter));
                }
            }
            //Inserting custom header
            if (mItems.size() > 0) {
                mItems.add(0, new ReportGroup(true));
            }
            //Adding header for standard reports
            mItems.add(new ReportGroup(false));
            //Adding standard reports
            for (ReportPresenter presenter : reports) {
                if (StringUtils.isEmpty(presenter.ConfigName)) {
                    mItems.add(new ReportItem(presenter));
                }
            }
            notifyDataSetChanged();

            if (firstTime) {
                firstTime = false;
                if (getActivity() != null) {
                    int id = getActivity().getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
                    if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        ReportPresenter presenter = ReportWidgetConfigureActivity.load(getActivity(), id);
                        if (presenter != null) {
                            for (ReportPresenter p : reports) {
                                if (p.ReportType == presenter.ReportType && !StringUtils.textChanged(p.ConfigName, presenter.ConfigName)) {
                                    mViewModel.selectReport(p);
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        @Override
        public int getItemViewType(int position) {
            CustomReportItem item = mItems.get(position);
            return item.IsHeader ? 0 : 1;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            CustomReportItem item = mItems.get(position);
            if (item.IsHeader) {
                ((ReportGroupHolder) holder).bind(((ReportGroup) item).IsCustom);
            } else {
                ((ReportItemHolder) holder).bind(((ReportItem) item).Presenter);
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            RecyclerView.ViewHolder viewHolder = (viewType == 0)
                    ? new ReportGroupHolder(layoutInflater, parent)
                    : new ReportItemHolder(layoutInflater, parent);
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getBindingAdapterPosition());
                return false;
            });
            return viewHolder;
        }

        @Override
        public List<?> getAdapterData() {
            return mItems;
        }
    }

}
