package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.R;

public class ScheduledTransactionGroupHolder extends RecyclerView.ViewHolder {
    private TextView mTitleTextView;
    private TextView mAmountTextView;

    ScheduledTransactionGroupHolder(LayoutInflater inflater, ViewGroup parent) {
        super(inflater.inflate(R.layout.list_item_scheduled_transaction_group, parent, false));

        mTitleTextView = itemView.findViewById(R.id.schedule_group_title);
        mAmountTextView = itemView.findViewById(R.id.schedule_group_amount);
    }

    public void bind(ScheduleHeader item, Currency currency) {
        mTitleTextView.setText(item.GroupTitle);
        mAmountTextView.setText(currency.amountToText(item.Amount));
    }
}
