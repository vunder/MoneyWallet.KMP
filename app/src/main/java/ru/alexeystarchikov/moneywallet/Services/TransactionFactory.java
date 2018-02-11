package ru.alexeystarchikov.moneywallet.Services;

import android.content.Context;
import android.text.TextUtils;

import java.util.Calendar;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

public class TransactionFactory {

    public static Transaction fromScheduledTransaction(ScheduledTransaction scheduledTransaction, Context context) {
        Transaction transaction = new Transaction();

        transaction.setReceiverId(scheduledTransaction.getReceiverId());
        transaction.setDate(Calendar.getInstance(Locale.getDefault()).getTime());
        transaction.setAccountId(scheduledTransaction.getAccountId());
        transaction.setAmount(scheduledTransaction.getAmount());
        transaction.setCategoryId(scheduledTransaction.getCategoryId());
        transaction.setProjectId(scheduledTransaction.getProjectId());
        transaction.setConfirmed(scheduledTransaction.isConfirmed());
        if (scheduledTransaction.isGenerateNumber() && context != null) {
            String numberText = MoneyWalletDatabase.getInstance(context.getApplicationContext())
                    .getTransactionDao()
                    .getLatestNumber(transaction.getAccountId());
            int number = 1;
            if (numberText != null && !TextUtils.isEmpty(numberText)) {
                number = Integer.parseInt(numberText) + 1;
            }
            transaction.setNumber(Integer.toString(number));
        }
        if (scheduledTransaction.getMemo() != null) {
            if (context != null) {
                String memo = MemoTemplatesHelper.processTemplates(context, scheduledTransaction.getMemo(),
                        transaction.getDate());
                transaction.setMemo(memo);
            } else {
                transaction.setMemo(scheduledTransaction.getMemo());
            }
        }
        transaction.setContact(scheduledTransaction.getContact());

        return transaction;
    }
}
