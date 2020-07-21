package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Resources;
import android.util.TypedValue;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class ScheduledTransactionHolder extends RecyclerView.ViewHolder implements View.OnClickListener, View.OnCreateContextMenuListener {
    private ScheduledTransaction mTransaction;
    private TextView mYearTextView;
    private TextView mDateTextView;
    private ImageView mIconTextView;
    private TextView mAmountTextView;
    private TextView mAccountTextView;
    private TextView mReceiverTextView;
    private TextView mCategoryTextView;
    private TextView mProjectTextView;
    private TextView mMemoTextView;

    ScheduledTransactionHolder(LayoutInflater inflater, ViewGroup parent, boolean addMargins) {
        super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));

        if (addMargins) {
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) itemView.getLayoutParams();
            Resources r = itemView.getContext().getResources();
            int px = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    8,
                    r.getDisplayMetrics()
            );
            lp.setMarginStart(px);
            lp.setMarginEnd(px);
        }

        if (addMargins) {
            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
        }
        mIconTextView = itemView.findViewById(R.id.schedule_icon);
        mYearTextView = itemView.findViewById(R.id.schedule_date_year);
        mDateTextView = itemView.findViewById(R.id.schedule_date);
        mAmountTextView = itemView.findViewById(R.id.schedule_amount);
        mAccountTextView = itemView.findViewById(R.id.schedule_account);
        mReceiverTextView = itemView.findViewById(R.id.schedule_receiver);
        mCategoryTextView = itemView.findViewById(R.id.schedule_category);
        mProjectTextView = itemView.findViewById(R.id.schedule_project);
        mMemoTextView = itemView.findViewById(R.id.schedule_memo);
    }

    public void bind(ScheduledTransaction transaction,
                     Dictionary<Integer, Currency> currencies,
                     Dictionary<Integer, String> accounts,
                     Dictionary<Integer, String> receivers,
                     Dictionary<Integer, String> categories,
                     Dictionary<Integer, String> projects,
                     boolean hasSplits) {
        mTransaction = transaction;
        boolean once = mTransaction.getType() == ScheduleType.Once;
        mIconTextView.setImageResource(once ?
                R.drawable.ic_insert_invitation_black_24dp :
                R.drawable.ic_repeat_black_24dp
        );
        int year = DateTimeHelper.getYear(mTransaction.getNextPayDate());
        if (year != DateTimeHelper.getYear()) {
            mYearTextView.setText(String.valueOf(year));
            mYearTextView.setVisibility(View.VISIBLE);
        } else {
            mYearTextView.setVisibility(View.GONE);
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
        mDateTextView.setText(dateFormat.format(mTransaction.getNextPayDate()));
        mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
        if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            mAmountTextView.setTextColor(getColor(itemView.getContext(), R.color.amountNegative));
        } else {
            mAmountTextView.setTextColor(getColor(itemView.getContext(), R.color.amountPositive));
        }
        mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
        if (mTransaction.getReceiverId() != null) {
            mReceiverTextView.setText(receivers.get(mTransaction.getReceiverId()));
            mReceiverTextView.setVisibility(View.VISIBLE);
        } else {
            mReceiverTextView.setVisibility(View.GONE);
        }
        if (mTransaction.getCategoryId() != null) {
            mCategoryTextView.setText(categories.get(mTransaction.getCategoryId()));
            mCategoryTextView.setVisibility(View.VISIBLE);
        } else if (hasSplits) {
            mCategoryTextView.setText(R.string.has_splits_text);
            mCategoryTextView.setVisibility(View.VISIBLE);
        } else {
            mCategoryTextView.setVisibility(View.GONE);
        }
        if (mTransaction.getProjectId() != null) {
            mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
            mProjectTextView.setVisibility(View.VISIBLE);
        } else if (hasSplits) {
            mProjectTextView.setText(R.string.has_splits_text);
            mProjectTextView.setVisibility(View.VISIBLE);
        } else {
            mProjectTextView.setVisibility(View.GONE);
        }
        String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
        if (memo.length() > 0) {
            memo = MemoTemplatesHelper.processTemplates(itemView.getContext(), memo,
                    mTransaction.getNextPayDate());
            mMemoTextView.setText(memo);
            mMemoTextView.setVisibility(View.VISIBLE);
        } else {
            mMemoTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onClick(View view) {
        Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(itemView.getContext(), mTransaction.getId());
        itemView.getContext().startActivity(scheduledTransactionIntent);
    }

    @Override
    public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                    ContextMenu.ContextMenuInfo contextMenuInfo) {
        MenuInflater inflater = ((Activity) itemView.getContext()).getMenuInflater();
        inflater.inflate(R.menu.context_menu_schedule_item, contextMenu);
    }
}
