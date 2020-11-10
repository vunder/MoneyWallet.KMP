package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ISecondaryValue;

public class ReportViewListFragment extends ReportViewFragmentBase {
    @BindView(R.id.list_view)
    RecyclerView mListView;
    @BindView(R.id.total_value_title)
    TextView mTotalValueTitleTextView;
    @BindView(R.id.total_value)
    TextView mTotalValueTextView;

    private Unbinder unbinder;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_list, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupListView();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ReportListAdapter adapter = (ReportListAdapter) mListView.getAdapter();
        if (adapter != null) {
            getViewModel().chartItems().observe(getViewLifecycleOwner(), adapter::setItems);
        }
        getViewModel().totalValueText().observe(getViewLifecycleOwner(), value -> {
            mTotalValueTitleTextView.setVisibility(View.VISIBLE);
            mTotalValueTextView.setVisibility(View.VISIBLE);
            mTotalValueTextView.setText(value);
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupListView() {
        mListView.setLayoutManager(new LinearLayoutManager(getContext()));
        ReportListAdapter adapter = new ReportListAdapter();
        mListView.setAdapter(adapter);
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
                    mSecondaryValue.setText(getViewModel().reportCurrency().amountToText(value));
                }
            } else {
                mSecondaryValue.setVisibility(View.GONE);
            }
            mValue.setText(getViewModel().reportCurrency().amountToText(item.Value));
        }

        @Override
        public void onClick(View v) {
            getViewModel().setChartItem(mChartItem);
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
            mItems = items;
            diffResult.dispatchUpdatesTo(this);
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
