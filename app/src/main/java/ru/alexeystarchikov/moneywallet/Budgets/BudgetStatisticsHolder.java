package ru.alexeystarchikov.moneywallet.Budgets;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;

class BudgetStatisticsHolder extends RecyclerView.ViewHolder {
    BudgetStatisticsHolder(LayoutInflater inflater, ViewGroup parent) {
        super(inflater.inflate(R.layout.list_item_budget_statistics, parent, false));
    }

    void bind(BudgetDetailsViewModel.PeriodInfo info) {

    }
}
