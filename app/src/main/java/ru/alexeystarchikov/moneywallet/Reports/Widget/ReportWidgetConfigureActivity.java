package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;

public class ReportWidgetConfigureActivity extends AppCompatActivity {
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.reports_recycler_view)
    RecyclerView reportRecyclerView;

    private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getApplication()).getAppComponent().inject(this);

        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        setResult(RESULT_CANCELED);

        setContentView(R.layout.report_widget_configure);
        setTitle(R.string.widget_report_title);
        ButterKnife.bind(this);

        // Find the widget id from the intent.
        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        if (extras != null) {
            mAppWidgetId = extras.getInt(
                    AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateView();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_report_widget, menu);
//        menu.findItem(R.id.save).setEnabled(false);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.save) {
            Intent resultValue = new Intent();
            resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
            setResult(RESULT_OK, resultValue);
            finish();

            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void updateView() {
        ReportsViewModel viewModel = new ViewModelProvider(this, viewModelFactory).get(ReportsViewModel.class);
        ReportAdapter adapter = new ReportAdapter(null);
        viewModel.getReports().observe(this, adapter::setItems);
        StickyLayoutManager layoutManager = new StickyLayoutManager(this, adapter);
        layoutManager.elevateHeaders(true);
        reportRecyclerView.setLayoutManager(layoutManager);
        reportRecyclerView.setAdapter(adapter);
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
        public boolean selected;

        private ReportItem(ReportPresenter presenter) {
            Presenter = presenter;
        }
    }

    private interface Listener {
        void OnClick(int position);
    }

    private static class ReportItemHolder extends RecyclerView.ViewHolder {
        private TextView mName;
        private TextView mDescription;
        private ImageView selectionImageView;

        private ReportItemHolder(LayoutInflater inflater, ViewGroup parent, Listener listener) {
            super(inflater.inflate(R.layout.list_item_report, parent, false));

            mName = itemView.findViewById(R.id.report_name);
            mDescription = itemView.findViewById(R.id.report_description);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            itemView.setOnClickListener(v -> listener.OnClick(getBindingAdapterPosition()));
        }

        private void bind(ReportPresenter presenter, boolean selected) {
            mName.setText(presenter.Name);
            mDescription.setText(presenter.Description);
            selectionImageView.setVisibility(selected ? View.VISIBLE : View.GONE);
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
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        @Override
        public long getItemId(int position) {
            return position;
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
                ReportItem reportItem = (ReportItem) item;
                ((ReportItemHolder) holder).bind(reportItem.Presenter, reportItem.selected);
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(ReportWidgetConfigureActivity.this);
            return (viewType == 0)
                    ? new ReportGroupHolder(layoutInflater, parent)
                    : new ReportItemHolder(
                    layoutInflater,
                    parent,
                    position -> {
                        int oldPosition = -1;
                        for (CustomReportItem item : mItems) {
                            if (item instanceof ReportItem && ((ReportItem) item).selected) {
                                oldPosition = mItems.indexOf(item);
                                break;
                            }
                        }
                        if (oldPosition >= 0) {
                            ReportItem reportItem = (ReportItem) mItems.get(oldPosition);
                            reportItem.selected = false;
                            notifyItemChanged(oldPosition);
                        }
                        ReportItem reportItem = (ReportItem) mItems.get(position);
                        reportItem.selected = true;
                        notifyItemChanged(position);
                    }
            );
        }

        @Override
        public List<?> getAdapterData() {
            return mItems;
        }
    }
}
