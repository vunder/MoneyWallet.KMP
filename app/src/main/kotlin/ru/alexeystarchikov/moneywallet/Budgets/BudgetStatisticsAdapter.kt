package ru.alexeystarchikov.moneywallet.Budgets;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;

public class BudgetStatisticsAdapter extends RecyclerView.Adapter<BudgetStatisticsHolder> {
    private List<BudgetDetailsViewModel.PeriodInfo> statistics;

    @NonNull
    @Override
    public BudgetStatisticsHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new BudgetStatisticsHolder(inflater, parent);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetStatisticsHolder holder, int position) {
        holder.bind(statistics.get(position));
    }

    @Override
    public int getItemCount() {
        return statistics != null ? statistics.size() : 0;
    }

    public void setItems(List<BudgetDetailsViewModel.PeriodInfo> value) {
        statistics = value;
        notifyDataSetChanged();
    }
}
