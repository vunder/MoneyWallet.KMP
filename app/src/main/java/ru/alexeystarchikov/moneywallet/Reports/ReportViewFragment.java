package ru.alexeystarchikov.moneywallet.Reports;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.daimajia.numberprogressbar.NumberProgressBar;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.LargeValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.sqlite.db.SupportSQLiteQuery;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ISecondaryValue;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.TransactionAdapter;

import static androidx.core.content.ContextCompat.getColor;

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
    private CustomReportViewModel mViewModel;
    private Unbinder mUnbinder;
    private TransactionAdapter mAdapter;
    @BindView(R.id.line_chart)
    LineChart mLineChart;
    @BindView(R.id.pie_chart)
    PieChart mPieChart;
    @BindView(R.id.list_view)
    RecyclerView mListView;
    @BindView(R.id.list_transactions)
    RecyclerView mTransactionsView;
    @BindView(R.id.progressBar)
    NumberProgressBar mProgressBar;
    @BindView(R.id.total_value_title)
    TextView mTotalValueTitleTextView;
    @BindView(R.id.total_value)
    TextView mTotalValueTextView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(presenter.ReportType);
                mViewModel.setPresenter(presenter, getActivity());
            }
            if (mViewModel == null) {
                getActivity().onBackPressed();
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_report_chart, container, false);
        mUnbinder = ButterKnife.bind(this, view);

        if (mViewModel == null) {
            return view;
        }

        mTransactionsView.setLayoutManager(new LinearLayoutManager(getContext()));

        int count = 0;
        if (mViewModel.hasLineView()) {
            ++count;
        }
        if (mViewModel.hasBarView()) {
            ++count;
        }
        if (mViewModel.hasPieView()) {
            ++count;
        }
        if (mViewModel.hasListView()) {
            ++count;
        }
        BottomNavigationView navigation = view.findViewById(R.id.report_selection);
        if (count <= 1) {
            navigation.setVisibility(View.GONE);
        } else {
            navigation.setOnNavigationItemSelectedListener(menuItem -> {
                changeCurrentView(menuItem.getItemId());
                return true;
            });
        }

        Menu menu = navigation.getMenu();
        menu.findItem(R.id.report_view_line).setVisible(mViewModel.hasLineView());
        menu.findItem(R.id.report_view_bar).setVisible(mViewModel.hasBarView());
        menu.findItem(R.id.report_view_pie).setVisible(mViewModel.hasPieView());
        menu.findItem(R.id.report_view_list).setVisible(mViewModel.hasListView());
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

        if (mViewModel.hasLineView() && mLineChart != null) {
            setupLineChart();
        }
        if (mViewModel.hasPieView() && mPieChart != null) {
            setupPieChart();
        }
        if (mViewModel.hasListView() && mListView != null) {
            setupListView();
        }

        mViewModel.refresh();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.reportTitle().observe(getViewLifecycleOwner(), title ->
        {
            if (getActivity() != null) {
                ActionBar actionBar = ((ReportsActivity) getActivity()).getSupportActionBar();
                if (actionBar != null) {
                    actionBar.setTitle(title);
                }
            }
        });
        mViewModel.progress().observe(getViewLifecycleOwner(), progress -> {
            if (progress != null && progress > 0) {
                mProgressBar.setVisibility(View.VISIBLE);
                mProgressBar.setProgress(progress);
            } else {
                mProgressBar.setVisibility(View.INVISIBLE);
            }
        });
        if (mViewModel.hasLineView() && mLineChart != null) {
            observeLineChart();
        }
        if (mViewModel.hasPieView() && mPieChart != null) {
            observePieChart();
        }
        if (mViewModel.hasListView() && mListView != null) {
            observeListView();
        }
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
        if (mTransactionsView.getVisibility() == View.VISIBLE) {
            mTransactionsView.setVisibility(View.GONE);
            mListView.setVisibility(View.VISIBLE);
            return false;
        }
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
        mListView.setVisibility(id == R.id.report_view_list ? View.VISIBLE : View.GONE);
        mLineChart.setVisibility(id == R.id.report_view_line ? View.VISIBLE : View.GONE);
        mPieChart.setVisibility(id == R.id.report_view_pie ? View.VISIBLE : View.GONE);
        mTransactionsView.setVisibility(View.GONE);
        updateTotalVisibility();
    }

    private void updateTotalVisibility() {
        boolean totalVisible = mListView.getVisibility() == View.VISIBLE && mTransactionsView.getVisibility() == View.GONE;
        mTotalValueTitleTextView.setVisibility(totalVisible ? View.VISIBLE : View.GONE);
        mTotalValueTextView.setVisibility(totalVisible ? View.VISIBLE : View.GONE);
    }

    private boolean isCurrentView(int id) {
        return (id == R.id.report_view_list && mListView.getVisibility() == View.VISIBLE) ||
                (id == R.id.report_view_line && mLineChart.getVisibility() == View.VISIBLE) ||
                (id == R.id.report_view_pie && mPieChart.getVisibility() == View.VISIBLE);
    }

    private void setupLineChart() {
        mLineChart.getAxisRight().setEnabled(false);
//        mLineChart.getAxisLeft().setValueFormatter((value, axis) -> currency.amountToText(BigDecimal.valueOf(value)));
        mLineChart.getAxisLeft().setValueFormatter(new LargeValueFormatter());

        DateFormat dateFormat = null;
        switch (mViewModel.getFrequency()) {
            case Day:
            case Week:
                dateFormat = DateFormat.getDateInstance(DateFormat.SHORT);
                break;
            case Month:
                dateFormat = new SimpleDateFormat("MMM yy", Locale.getDefault());
                break;
            case Year:
                dateFormat = new SimpleDateFormat("yyyy", Locale.getDefault());
                break;
        }
        final DateFormat finalDateFormat = dateFormat;
        mLineChart.getXAxis().setValueFormatter((value, axis) -> finalDateFormat.format(value));
        mLineChart.getLegend().setEnabled(false);
        mLineChart.getDescription().setEnabled(false);
        mLineChart.animateX(500);
        if (getContext() != null) {
            mLineChart.getAxisLeft().setTextColor(getTextColor(getContext()));
            mLineChart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }

    private void observeLineChart() {
        mViewModel.data().observe(getViewLifecycleOwner(), list -> {
            mLineChart.clear();
            Currency currency = mViewModel.reportCurrency();
            if (list != null && !list.isEmpty()) {
                List<Entry> entries = new ArrayList<>();
                for (ChartItem item : list) {
                    entries.add(new Entry(item.Date.getTime(), item.Value.floatValue()));
                }

//                float groupSpace = 0.06f;
//                float barSpace = 0.02f; // x2 dataset
//                float barWidth = 0.45f; // x2 dataset
                // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
                LineDataSet lineDataSet = new LineDataSet(entries, mViewModel.reportTitle().getValue());
                lineDataSet.setColor(Color.rgb(107, 212, 224));
                LineData lineData = new LineData(lineDataSet);
                lineData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    lineData.setValueTextColor(getTextColor(getContext()));
                }
                //barData.setBarWidth(barWidth); // set the width of each bar
                mLineChart.setData(lineData);
//                if (list.size() > 0) {
//                    mLineChart.groupBars(list.get(0).Date.getTime(), groupSpace, barSpace); // perform the "explicit" grouping
//                    mLineChart.getXAxis().setAxisMinimum(list.get(0).Date.getTime());
//                    mLineChart.getXAxis().setAxisMaximum(list.get(list.size() - 1).Date.getTime() + 1);
//                }
                mLineChart.invalidate();
            }
        });
    }

    private void setupPieChart() {
        mPieChart.getDescription().setEnabled(false);
        mPieChart.animateY(500);
        mPieChart.setHoleRadius(0);
        mPieChart.setTransparentCircleRadius(0);
        mPieChart.setUsePercentValues(false);

        Legend legend = mPieChart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setTextColor(getTextColor(getContext()));
    }

    private void observePieChart() {
        mViewModel.data().observe(getViewLifecycleOwner(), list -> {
            mPieChart.clear();
            if (list != null && !list.isEmpty()) {
                Currency currency = mViewModel.reportCurrency();
                List<PieEntry> entries = new ArrayList<>();
                for (ChartItem item : list) {
                    entries.add(new PieEntry(item.Value.abs().floatValue(), item.Title));
                }

                PieDataSet dataSet = new PieDataSet(entries, "");

                ArrayList<Integer> colors = new ArrayList<>();
                for (int c : ColorTemplate.COLORFUL_COLORS) {
                    colors.add(c);
                }
                colors.add(ColorTemplate.getHoloBlue());
                for (int c : ColorTemplate.JOYFUL_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.PASTEL_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.VORDIPLOM_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.LIBERTY_COLORS) {
                    colors.add(c);
                }
                dataSet.setColors(colors);

                PieData pieData = new PieData(dataSet);
                pieData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    pieData.setValueTextColor(getTextColor(getContext()));
                }
                mPieChart.setData(pieData);
                mPieChart.highlightValues(null);
                mPieChart.invalidate();
            }
        });
    }

    private void setupListView() {
        mListView.setLayoutManager(new LinearLayoutManager(getContext()));
        ReportListAdapter adapter = new ReportListAdapter();
        mListView.setAdapter(adapter);
    }

    private void observeListView() {
        ReportListAdapter adapter = (ReportListAdapter) mListView.getAdapter();
        if (adapter != null) {
            mViewModel.data().observe(getViewLifecycleOwner(), adapter::setItems);
        }
        mViewModel.totalValueText().observe(getViewLifecycleOwner(), value -> mTotalValueTextView.setText(value));
    }

    private void selectChartItem(ChartItem item) {
        if (mViewModel instanceof ReportItemTransaction) {
            SupportSQLiteQuery query = ((ReportItemTransaction)mViewModel).createTransactionsQuery(item);
            if (query != null) {
                mTransactionsView.setVisibility(View.VISIBLE);
                mListView.setVisibility(View.GONE);
                updateTotalVisibility();
                if (mAdapter != null) {
                    mAdapter.mTransactionsList.removeObservers(this);
                }
                mAdapter = new TransactionAdapter(
                        getActivity(),
                        mDatabase,
                        mDatabase.getTransactionDao().getTransactions(query),
                        true,
                        false
                );
                mAdapter.mTransactionsList.observe(this, pagedList ->
                {
                    mAdapter.submitList(pagedList);
                    //TODO: Add "No transactions" text in case there is no transactions
//            view.findViewById(R.id.account_details_no_transactions).setVisibility(
//                    mDatabase.getTransactionDao()
//                            .getCountForAccount(mAccount.getId()) == 0 ?
//                            View.VISIBLE :
//                            View.GONE
//            );
                });
                mTransactionsView.setAdapter(mAdapter);
            }
        }
    }

    private int getTextColor(Context context) {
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

    private class ReportLineHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private TextView mTitle;
        private TextView mValue;
        private TextView mSecondaryValue;
        private ChartItem mChartItem;

        ReportLineHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_line, parent, false));

            mTitle = itemView.findViewById(R.id.report_line_title);
            mValue = itemView.findViewById(R.id.report_line_value);
            mSecondaryValue = itemView.findViewById(R.id.report_line_value_second);
            int color = mValue.getCurrentTextColor();
            int r = Color.red(color);
            int g = Color.green(color);
            int b = Color.blue(color);
            int a = Color.alpha(color);
            mValue.setTextColor(Color.argb((int) (a * 0.8), r, g, b));
            itemView.setOnClickListener(this);
        }

        public void bind(ChartItem item) {
            mChartItem = item;
            mTitle.setText(item.Title);
            if (item instanceof ISecondaryValue) {
                BigDecimal value = ((ISecondaryValue) item).getSecondaryValue();
                if (item.Value.compareTo(value) == 0) {
                    mSecondaryValue.setVisibility(View.GONE);
                } else {
                    mSecondaryValue.setVisibility(View.VISIBLE);
                    mSecondaryValue.setText(mViewModel.reportCurrency().amountToText(value));
                }
            } else {
                mSecondaryValue.setVisibility(View.GONE);
            }
            mValue.setText(mViewModel.reportCurrency().amountToText(item.Value));
        }

        @Override
        public void onClick(View v) {
            selectChartItem(mChartItem);
        }
    }

    private class ReportListAdapter extends RecyclerView.Adapter<ReportLineHolder> {
        private List<? extends ChartItem> mItems = new ArrayList<>();

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReportLineHolder reportLineHolder, int position) {
            reportLineHolder.bind(mItems.get(position));
        }

        @NonNull
        @Override
        public ReportLineHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int position) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReportLineHolder(layoutInflater, viewGroup);
        }

        void setItems(List<? extends ChartItem> items) {
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new ChartItemDiffCallback(items, mItems));
            diffResult.dispatchUpdatesTo(this);
            mItems = items;
            notifyDataSetChanged();
        }

        private class ChartItemDiffCallback extends DiffUtil.Callback {

            List<? extends ChartItem> mOldItems;
            List<? extends ChartItem> mNewItems;

            ChartItemDiffCallback(List<? extends ChartItem> newItems, List<? extends ChartItem> oldItems) {
                this.mNewItems = newItems;
                this.mOldItems = oldItems;
            }

            @Override
            public int getOldListSize() {
                return mOldItems != null ? mOldItems.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return mNewItems != null ? mNewItems.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldItems.get(oldItemPosition).Id == mNewItems.get(newItemPosition).Id;
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldItems.get(oldItemPosition).Title.equals(mNewItems.get(newItemPosition).Title) &&
                        mOldItems.get(oldItemPosition).Value.compareTo(mNewItems.get(newItemPosition).Value) == 0;
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }

        }
    }

}
