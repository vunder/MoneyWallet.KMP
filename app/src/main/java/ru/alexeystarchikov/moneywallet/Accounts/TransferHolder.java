package ru.alexeystarchikov.moneywallet.Accounts;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

public class TransferHolder extends RecyclerView.ViewHolder {
    private ListItemTransactionTransferBinding binding;
    private Transaction transaction;
    private SimpleDateFormat mDateFormat;
    private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private boolean mShowTime;

    TransferHolder(ListItemTransactionTransferBinding binding, String dateFormat, boolean showTime,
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
                return true;
            });
        }

        mShowTime = showTime;
        binding.transferTime.setVisibility(mShowTime ? View.VISIBLE : View.GONE);

        mDateFormat = new SimpleDateFormat(dateFormat, Locale.getDefault());
    }

    public void bind(Transaction transaction,
                     Transaction otherTransaction,
                     BigDecimal balance,
                     MoneyWalletDatabase db,
                     Dictionary<Integer, Currency> currencies,
                     Dictionary<Integer, Account> accounts,
                     Dictionary<Integer, String> projects,
                     boolean hasLocation,
                     boolean hasImages,
                     boolean isActive) {

        this.transaction = transaction;
        binding.transferIconLocation.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
        binding.transferIconImages.setVisibility(hasImages ? View.VISIBLE : View.GONE);
        binding.transferIconConfirm.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
        int year = DateTimeHelper.getYear(transaction.getDate());
        if (year != DateTimeHelper.getYear()) {
            binding.transferDateYear.setText(String.valueOf(year));//Integer.toString(year));
            binding.transferDateYear.setVisibility(View.VISIBLE);
        } else {
            binding.transferDateYear.setVisibility(View.GONE);
        }
        binding.transferDate.setText(mDateFormat.format(transaction.getDate()));
        if (mShowTime) {
            binding.transferTime.setText(mTimeFormat.format(transaction.getDate()));
        }
        if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
            binding.transferNumber.setVisibility(View.VISIBLE);
            binding.transferNumber.setText(transaction.getNumber().trim());
        } else {
            binding.transferNumber.setVisibility(View.GONE);
        }
        binding.transferAmount.setText(currencies.get(transaction.getAccountId()).amountToText(transaction.getAmount()));
        if (balance != null) {
            binding.transferAccountNameOrBalance.setText(currencies.get(transaction.getAccountId()).amountToText(balance));
            binding.transferAccountNameOrBalance.setVisibility(View.VISIBLE);
        } else {
            binding.transferAccountNameOrBalance.setVisibility(View.GONE);
        }
        if (accounts.get(transaction.getAccountId()).getType() == AccountType.Loan) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                binding.transferSource.setText(
                        itemView.getContext().getString(R.string.transfer_from_debt_to_account_positive)
                );
            } else {
                binding.transferSource.setText(
                        itemView.getContext().getString(R.string.transfer_from_debt_to_account_negative)
                );
            }
            if (otherTransaction != null) {
                binding.transferDest.setText(
                        String.format(
                                "[%s]",
                                accounts.get(otherTransaction.getAccountId()).getName()
                        )
                );
            }
        } else if (otherTransaction != null) {
            if (db.getTransactionDao().getTransactionAccountType(otherTransaction.getAccountId())
                    == AccountType.Loan) {
                if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    binding.transferSource.setText(
                            itemView.getContext().getString(R.string.transfer_from_account_to_debt_positive)
                    );
                } else {
                    binding.transferSource.setText(
                            itemView.getContext().getString(R.string.transfer_from_account_to_debt_negative)
                    );
                }
                binding.transferDest.setText(
                        String.format(
                                "[%s]",
                                accounts.get(otherTransaction.getAccountId()).getName()
                        )
                );
            } else {
                binding.transferDest.setText(
                        String.format(
                                itemView.getContext().getString(R.string.transfer_dest),
                                accounts.get(transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? otherTransaction.getAccountId() : transaction.getAccountId()).getName()
                        )
                );
                binding.transferSource.setText(
                        String.format(
                                itemView.getContext().getString(R.string.transfer_source),
                                accounts.get(transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? transaction.getAccountId() : otherTransaction.getAccountId()).getName()
                        )
                );
            }
        }
        if (transaction.getProjectId() != null) {
            binding.transferProject.setText(projects.get(transaction.getProjectId()));
            binding.transferProject.setVisibility(View.VISIBLE);
        } else {
            binding.transferProject.setVisibility(View.GONE);
        }
        String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
        if (memo.length() > 0) {
            memo = MemoTemplatesHelper.processTemplates(itemView.getContext(), memo,
                    transaction.getDate());
            binding.transferMemo.setText(memo);
            binding.transferMemo.setVisibility(View.VISIBLE);
        } else {
            binding.transferMemo.setVisibility(View.GONE);
        }
        itemView.setActivated(isActive);
        binding.selectionIcon.setVisibility(isActive ? View.VISIBLE : View.GONE);
    }
}
