package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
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
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;
import com.jaredrummler.android.colorpicker.ColorPickerDialog;
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener;
import com.microsoft.appcenter.crashes.Crashes;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.BarChartRenderInterface;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.LineChartRenderInterface;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.PieChartRenderInterface;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;

public class ReportWidgetConfigureActivity extends AppCompatActivity implements ColorPickerDialogListener {
    private static final String PREFS_NAME = ReportWidget.class.getCanonicalName();
    private static final String CONFIG_PREFIX_KEY = "config_";
    private static final String CLASS_PREFIX_KEY = "class_";
    private static final String NAME_PREFIX_KEY = "name_";
    private static final String VIEW_TYPE_PREFIX_KEY = "view_type_";
    private static final String WIDTH_PREFIX_KEY = "width_";
    private static final String HEIGHT_PREFIX_KEY = "height_";
    private static final String BACKGROUND_COLOR_PREFIX_KEY = "background_";

    public static void save(Context context, int appWidgetId, String config, String className, String name, int viewType) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(CONFIG_PREFIX_KEY + appWidgetId, config)
                .putString(CLASS_PREFIX_KEY + appWidgetId, className)
                .putString(NAME_PREFIX_KEY + appWidgetId, name)
                .putInt(VIEW_TYPE_PREFIX_KEY + appWidgetId, viewType)
                .apply();
    }

    public static void save(Context context, int appWidgetId, int width, int height) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(WIDTH_PREFIX_KEY + appWidgetId, width)
                .putInt(HEIGHT_PREFIX_KEY + appWidgetId, height)
                .apply();
    }

    static void saveBackgroundColor(Context context, int appWidgetId, int color) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(BACKGROUND_COLOR_PREFIX_KEY + appWidgetId, color)
                .apply();
    }

    public static ReportPresenter load(Context context, int appWidgetId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String config = preferences.getString(CONFIG_PREFIX_KEY + appWidgetId, "");
        String className = preferences.getString(CLASS_PREFIX_KEY + appWidgetId, "");
        String name = preferences.getString(NAME_PREFIX_KEY + appWidgetId, "");
        if (StringUtils.isEmpty(className))
            return null;
        try {
            return new ReportPresenter(Class.forName(className).asSubclass(CustomReportViewModel.class), name, "", config);
        } catch (ClassNotFoundException e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "load report widget config");
                put("appWidgetId", String.valueOf(appWidgetId));
                put("config", config);
                put("class", className);
                put("name", name);
            }};
            Crashes.trackError(e, properties, Collections.emptyList());
            return null;
        }
    }

    public static int getMode(Context context, int appWidgetId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return preferences.getInt(VIEW_TYPE_PREFIX_KEY + appWidgetId, -1);
    }

    static int loadBackgroundColor(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(BACKGROUND_COLOR_PREFIX_KEY + appWidgetId, Color.TRANSPARENT);
    }

    public static void remove(Context context, int appWidgetId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        preferences
                .edit()
                .remove(CONFIG_PREFIX_KEY + appWidgetId)
                .remove(CLASS_PREFIX_KEY + appWidgetId)
                .remove(NAME_PREFIX_KEY + appWidgetId)
                .remove(VIEW_TYPE_PREFIX_KEY + appWidgetId)
                .remove(WIDTH_PREFIX_KEY + appWidgetId)
                .remove(HEIGHT_PREFIX_KEY + appWidgetId)
                .apply();
        File file = new File(context.getFilesDir(), appWidgetId + ".png");
        if (file.exists() && !file.delete())
            Log.e(ReportWidgetConfigureActivity.class.getSimpleName(), "Cannot delete file " + file.getPath());
    }

    static void removePreferences(Context context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }

    public static void launchReportUpdater(Context context, int widgetId) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!sharedPreferences.contains(WIDTH_PREFIX_KEY + widgetId) || !sharedPreferences.contains(HEIGHT_PREFIX_KEY + widgetId)) {
            AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
            Bundle options = appWidgetManager.getAppWidgetOptions(widgetId);
            ReportWidgetConfigureActivity.save(context, widgetId, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 100), options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 100));
        }

        Data inputData = new Data.Builder()
                .putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .putString("name", sharedPreferences.getString(NAME_PREFIX_KEY + widgetId, ""))
                .putString("config", sharedPreferences.getString(CONFIG_PREFIX_KEY + widgetId, ""))
                .putString("class", sharedPreferences.getString(CLASS_PREFIX_KEY + widgetId, ""))
                .putInt("mode", sharedPreferences.getInt(VIEW_TYPE_PREFIX_KEY + widgetId, -1))
                .putInt("width", sharedPreferences.getInt(WIDTH_PREFIX_KEY + widgetId, 100))
                .putInt("height", sharedPreferences.getInt(HEIGHT_PREFIX_KEY + widgetId, 100))
                .build();
        OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(ReportUpdateWorker.class)
                .addTag(ReportUpdateWorker.JOB_UNIQUE_NAME)
                .setInputData(inputData)
                .build();
        WorkManager.getInstance(context).enqueue(workRequest);
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.reports_recycler_view)
    RecyclerView reportRecyclerView;

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private ReportAdapter adapter;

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
            appWidgetId = extras.getInt(
                    AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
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
            ReportItem reportItem = adapter.getCurrentReportItem();
            if (reportItem != null) {
                save(this, appWidgetId, reportItem.Presenter.ConfigName, reportItem.Presenter.ReportType.getName(), reportItem.Presenter.Name, reportItem.mode);
                launchReportUpdater(this, appWidgetId);

                Intent resultValue = new Intent()
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                setResult(RESULT_OK, resultValue);
                finish();
            }
            return true;
        } else if (item.getItemId() == R.id.color) {
            int color = loadBackgroundColor(this, appWidgetId);
            ColorPickerDialog.newBuilder()
                    .setShowAlphaSlider(true)
                    .setColor(color)
                    .show(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onColorSelected(int dialogId, int color) {
        reportRecyclerView.setBackgroundColor(color);
        saveBackgroundColor(this, appWidgetId, color);
    }

    @Override
    public void onDialogDismissed(int dialogId) {

    }

    private void updateView() {
        ReportsViewModel viewModel = new ViewModelProvider(this, viewModelFactory).get(ReportsViewModel.class);
        adapter = new ReportAdapter(null);
        viewModel.getReports().observe(this, reports -> {
            adapter.setItems(reports);
            ReportPresenter presenter = load(this, appWidgetId);
            if (presenter != null) {
                for (int i = 0; i < adapter.mItems.size(); ++i) {
                    if (adapter.mItems.get(i) instanceof ReportItem) {
                        ReportItem reportItem = (ReportItem) adapter.mItems.get(i);
                        if (!StringUtils.textChanged(reportItem.Presenter.ConfigName, presenter.ConfigName) &&
                                reportItem.Presenter.ReportType == presenter.ReportType) {
                            reportItem.selected = true;
                            reportItem.mode = getMode(this, appWidgetId);
                            adapter.notifyItemChanged(i);
                            break;
                        }
                    }
                }
            }
        });
        StickyLayoutManager layoutManager = new StickyLayoutManager(this, adapter);
        layoutManager.elevateHeaders(true);
        reportRecyclerView.setLayoutManager(layoutManager);
        reportRecyclerView.setAdapter(adapter);
        int color = loadBackgroundColor(this, appWidgetId);
        reportRecyclerView.setBackgroundColor(color);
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
        boolean hasLine;
        boolean hasBar;
        boolean hasPie;
        public boolean selected;
        public int mode;

        private ReportItem(ReportPresenter presenter, boolean hasLine, boolean hasBar, boolean hasPie) {
            Presenter = presenter;
            this.hasLine = hasLine;
            this.hasBar = hasBar;
            this.hasPie = hasPie;
            mode = 0;
        }
    }

    private interface Listener {
        void OnClick(int position);
    }

    private static class ReportItemHolder extends RecyclerView.ViewHolder {
        private TextView mName;
        private TextView mDescription;
        private ImageView selectionImageView;
        private ImageView viewTypeImageView;
        ReportItem ri;

        private ReportItemHolder(LayoutInflater inflater, ViewGroup parent, Listener listener) {
            super(inflater.inflate(R.layout.list_item_report, parent, false));

            mName = itemView.findViewById(R.id.report_name);
            mDescription = itemView.findViewById(R.id.report_description);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            viewTypeImageView = itemView.findViewById(R.id.report_view_type);
            itemView.setOnClickListener(v -> listener.OnClick(getBindingAdapterPosition()));
        }

        private void bind(ReportItem reportItem) {
            this.ri = reportItem;
            mName.setText(ri.Presenter.Name);
            mDescription.setText(ri.Presenter.Description);
            selectionImageView.setVisibility(ri.selected ? View.VISIBLE : View.GONE);
            viewTypeImageView.setVisibility(ri.selected ? View.VISIBLE : View.GONE);
            if (ri.selected) {
                viewTypeImageView.setOnClickListener(v -> {
                    do {
                        ri.mode = (ri.mode + 1) % 3;
                    } while ((ri.mode == 0 && !ri.hasLine)
                            || (ri.mode == 1 && !ri.hasBar)
                            || (ri.mode == 2 && !ri.hasPie)
                    );
                    refreshViewTypeImage(ri.mode);
                });
                refreshViewTypeImage(ri.mode);
            } else {
                viewTypeImageView.setOnClickListener(null);
            }
        }

        private void refreshViewTypeImage(int mode) {
            switch (mode) {
                case 0:
                    viewTypeImageView.setImageResource(R.drawable.ic_show_chart_black_24dp);
                    break;
                case 1:
                    viewTypeImageView.setImageResource(R.drawable.ic_equalizer_black_24dp);
                    break;
                case 2:
                    viewTypeImageView.setImageResource(R.drawable.ic_pie_chart_black_24dp);
                    break;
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

        private ReportAdapter(List<ReportPresenter> reports) {
            if (reports != null) {
                setItems(reports);
            }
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
                ((ReportItemHolder) holder).bind(reportItem);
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
                        if (oldPosition == position)
                            return;
                        if (oldPosition >= 0) {
                            ReportItem reportItem = (ReportItem) mItems.get(oldPosition);
                            reportItem.selected = false;
                            notifyItemChanged(oldPosition);
                        }
                        ReportItem reportItem = (ReportItem) mItems.get(position);
                        reportItem.selected = true;
                        reportItem.mode = 0;
                        while ((reportItem.mode == 0 && !reportItem.hasLine)
                                || (reportItem.mode == 1 && !reportItem.hasBar)
                                || (reportItem.mode == 2 && !reportItem.hasPie)
                        ) {
                            reportItem.mode = (reportItem.mode + 1) % 3;
                        }
                        notifyItemChanged(position);
                    }
            );
        }

        @Override
        public List<?> getAdapterData() {
            return mItems;
        }

        private void setItems(List<ReportPresenter> reports) {
            mItems.clear();
            //Adding custom reports
            for (ReportPresenter presenter : reports) {
                String className = presenter.ReportType.getName().replace(".ViewModels.", ".Widget.Renders.").replace("ViewModel", "Render");
                Class<?> clazz;
                try {
                    clazz = Class.forName(className);
                } catch (ClassNotFoundException e) {
                    clazz = null;
                }
                if (!StringUtils.isEmpty(presenter.ConfigName) && clazz != null) {
                    mItems.add(new ReportItem(
                            presenter,
                            LineChartRenderInterface.class.isAssignableFrom(clazz),
                            BarChartRenderInterface.class.isAssignableFrom(clazz),
                            PieChartRenderInterface.class.isAssignableFrom(clazz)
                    ));
                }
            }
            //Inserting custom header
            int customReportsCount = mItems.size();
            if (customReportsCount > 0) {
                mItems.add(0, new ReportGroup(true));
                ++customReportsCount;
            }
            int pos = mItems.size();
            //Adding standard reports
            for (ReportPresenter presenter : reports) {
                String className = presenter.ReportType.getName().replace(".ViewModels.", ".Widget.Renders.").replace("ViewModel", "Render");
                Class<?> clazz;
                try {
                    clazz = Class.forName(className);
                } catch (ClassNotFoundException e) {
                    clazz = null;
                }
                if (StringUtils.isEmpty(presenter.ConfigName) && clazz != null) {
                    mItems.add(new ReportItem(
                            presenter,
                            LineChartRenderInterface.class.isAssignableFrom(clazz),
                            BarChartRenderInterface.class.isAssignableFrom(clazz),
                            PieChartRenderInterface.class.isAssignableFrom(clazz)
                    ));
                }
            }
            //Adding header for standard reports
            if (mItems.size() > customReportsCount) {
                mItems.add(pos, new ReportGroup(false));
            }
            notifyDataSetChanged();
        }

        private ReportItem getCurrentReportItem() {
            for (CustomReportItem item : mItems) {
                if (item instanceof ReportItem && ((ReportItem) item).selected) {
                    return (ReportItem) item;
                }
            }
            return null;
        }
    }
}
