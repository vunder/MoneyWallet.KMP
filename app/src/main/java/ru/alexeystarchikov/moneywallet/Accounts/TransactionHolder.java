package ru.alexeystarchikov.moneywallet.Accounts;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class TransactionHolder extends RecyclerView.ViewHolder {
    private ListItemTransactionBinding binding;
    private Transaction transaction;
    private SimpleDateFormat mDateFormat;
    private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private boolean mShowTime;

    TransactionHolder(ListItemTransactionBinding binding, String dateFormat, boolean showTime,
                      @Nullable OnIdClickListener clickListener,
                      @Nullable OnIdClickListener longClickListener) {
        super(binding.getRoot());

        this.binding = binding;

        if (clickListener != null) {
            itemView.setOnClickListener(v -> clickListener.onClick(transaction.getId()));
        }
        if (longClickListener != null) {
            itemView.setOnLongClickListener(v -> {
                longClickListener.onClick(transaction.getId());
                return false;
            });
        }

        mShowTime = showTime;
        binding.transactionTime.setVisibility(mShowTime ? View.VISIBLE : View.GONE);

        mDateFormat = new SimpleDateFormat(dateFormat, Locale.getDefault());
    }

    public void bind(Transaction transaction,
                     BigDecimal balance,
                     Dictionary<Integer, Currency> currencies,
                     Dictionary<Integer, String> receivers,
                     Dictionary<Integer, String> categories,
                     Dictionary<Integer, String> projects,
                     boolean hasSplits,
                     boolean hasLocation,
                     boolean hasImages,
                     boolean isActive) {

        this.transaction = transaction;
        binding.transactionIconType.setImageResource(
                transaction.getAmount().compareTo(BigDecimal.ZERO) > 0 ?
                        R.drawable.ic_arrow_income_24dp :
                        R.drawable.ic_arrow_expense_24dp);
        binding.transactionIconLocation.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
        binding.transactionIconImages.setVisibility(hasImages ? View.VISIBLE : View.GONE);
        binding.transactionIconConfirm.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
        int year = DateTimeHelper.getYear(transaction.getDate());
        if (year != DateTimeHelper.getYear()) {
            binding.transactionDateYear.setText(String.valueOf(year));//Integer.toString(year));
            binding.transactionDateYear.setVisibility(View.VISIBLE);
        } else {
            binding.transactionDateYear.setVisibility(View.GONE);
        }
        binding.transactionDate.setText(mDateFormat.format(transaction.getDate()));
        if (mShowTime) {
            binding.transactionTime.setText(mTimeFormat.format(transaction.getDate()));
        }
        if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
            binding.transactionNumber.setVisibility(View.VISIBLE);
            binding.transactionNumber.setText(transaction.getNumber().trim());
        } else {
            binding.transactionNumber.setVisibility(View.GONE);
        }
        binding.transactionAmount.setText(currencies.get(transaction.getAccountId()).amountToText(transaction.getAmount()));
        if (transaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            binding.transactionAmount.setTextColor(getColor(itemView.getContext(), R.color.amountNegative));
        } else {
            binding.transactionAmount.setTextColor(getColor(itemView.getContext(), R.color.amountPositive));
        }
        if (balance != null) {
            binding.transactionAccountNameOrBalance.setText(currencies.get(transaction.getAccountId()).amountToText(balance));
            binding.transactionAccountNameOrBalance.setVisibility(View.VISIBLE);
        } else {
            binding.transactionAccountNameOrBalance.setVisibility(View.GONE);
        }
        if (transaction.getReceiverId() != null) {
            binding.transactionReceiver.setText(receivers.get(transaction.getReceiverId()));
            binding.transactionReceiver.setVisibility(View.VISIBLE);
        } else {
            binding.transactionReceiver.setVisibility(View.GONE);
        }
        if (transaction.getCategoryId() != null) {
            binding.transactionCategory.setText(categories.get(transaction.getCategoryId()));
            binding.transactionCategory.setVisibility(View.VISIBLE);
        } else {
            if (hasSplits) {
                binding.transactionCategory.setText(itemView.getContext().getString(R.string.has_splits_text));
                binding.transactionCategory.setVisibility(View.VISIBLE);
            } else {
                binding.transactionCategory.setVisibility(View.GONE);
            }
        }
        if (transaction.getProjectId() != null) {
            binding.transactionProject.setText(projects.get(transaction.getProjectId()));
            binding.transactionProject.setVisibility(View.VISIBLE);
        } else {
            binding.transactionProject.setVisibility(View.GONE);
        }
        String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
        if (memo.length() > 0) {
            memo = MemoTemplatesHelper.processTemplates(itemView.getContext(), memo,
                    transaction.getDate());
            binding.transactionMemo.setText(memo);
            binding.transactionMemo.setVisibility(View.VISIBLE);
        } else {
            binding.transactionMemo.setVisibility(View.GONE);
        }
        itemView.setActivated(isActive);
        binding.selectionIcon.setVisibility(isActive ? View.VISIBLE : View.GONE);
    }
}
