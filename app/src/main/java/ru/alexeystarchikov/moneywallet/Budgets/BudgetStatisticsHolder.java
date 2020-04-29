package ru.alexeystarchikov.moneywallet.Budgets;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;

import static androidx.core.content.ContextCompat.getColor;

class BudgetStatisticsHolder extends RecyclerView.ViewHolder {
    private TextView periodTextView;
    private TextView amountTextView;
    private TextView differenceTextView;

    BudgetStatisticsHolder(LayoutInflater inflater, ViewGroup parent) {
        super(inflater.inflate(R.layout.list_item_budget_statistics, parent, false));

        periodTextView = itemView.findViewById(R.id.period);
        amountTextView = itemView.findViewById(R.id.amount);
        differenceTextView = itemView.findViewById(R.id.amount_diff);
    }

    void bind(BudgetDetailsViewModel.PeriodInfo info) {
        periodTextView.setText(info.Period);
        amountTextView.setText(info.Amount);
        differenceTextView.setText(info.AmountDiff);
        differenceTextView.setTextColor(getColor(
                itemView.getContext(),
                info.AmountDiff.startsWith("+")
                        ? R.color.amountPositive
                        : R.color.amountNegative)
        );
    }
}
