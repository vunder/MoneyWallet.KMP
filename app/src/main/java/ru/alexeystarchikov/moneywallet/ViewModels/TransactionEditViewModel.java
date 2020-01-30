package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionFragment;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionEditViewModel extends AndroidViewModel {
    private MutableLiveData<Boolean> mEditModeData = new MutableLiveData<>();
    private MutableLiveData<Account> mAccountData = new MutableLiveData<>();
    private MutableLiveData<Receiver> mReceiverData = new MutableLiveData<>();
    private MutableLiveData<Category> mCategoryData = new MutableLiveData<>();
    private MutableLiveData<Project> mProjectData = new MutableLiveData<>();
    private MoneyWalletDatabase mDatabase;
    private int mTransactionId;
    private Integer mOtherAccountId;
    private List<Split> mSplits;
    private Transaction mTransaction;

    @Inject
    TransactionEditViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        mDatabase = database;
    }

    public void init(int transactionId, boolean isDuplicate, boolean isScheduledTransaction, boolean editAndExecute) {
        mTransactionId = transactionId;
        boolean editMode = transactionId > 0 && !isDuplicate && !editAndExecute;
        mEditModeData.postValue(editMode);

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
        if (mTransactionId > 0) {
            if (!isScheduledTransaction) {
                mTransaction = mDatabase.getTransactionDao().get(mTransactionId);
                mHasSplits = mDatabase.getTransactionDao().hasSplits(mTransactionId);
                if (mTransaction.getOtherTransactionId() != null) {
                    Transaction otherTransaction = mDatabase.getTransactionDao().get(mTransaction.getOtherTransactionId());
                    if (otherTransaction != null) {
                        mOtherAccountId = otherTransaction.getAccountId();
                    } else {
                        mOtherAccountId = mDatabase.getAccountDao().all().get(0).getId();
                    }
                }
            } else {
                ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
                mTransaction = new Transaction();
                if (!editAndExecute) {
                    mTransaction.setId(mTransactionId);
                }
                mTransaction.setReceiverId(scheduledTransaction.getReceiverId());
                mTransaction.setDate(editAndExecute
                        ? Calendar.getInstance().getTime()
                        : scheduledTransaction.getDate());
                mTransaction.setAccountId(scheduledTransaction.getAccountId());
                mTransaction.setAmount(scheduledTransaction.getAmount());
                mTransaction.setCategoryId(scheduledTransaction.getCategoryId());
                mTransaction.setProjectId(scheduledTransaction.getProjectId());
                mTransaction.setConfirmed(scheduledTransaction.isConfirmed());
                if (scheduledTransaction.isGenerateNumber()) {
                    mTransaction.setNumber(getNextNumber());
                }
                mTransaction.setMemo(editAndExecute
                        ? MemoTemplatesHelper.processTemplates(getApplication(), scheduledTransaction.getMemo(), mTransaction.getDate())
                        : scheduledTransaction.getMemo());
                mTransaction.setContact(scheduledTransaction.getContact());
                mTransaction.setOtherTransactionId(scheduledTransaction.getOtherTransactionId());
                mHasSplits = mDatabase.getScheduledTransactionDao().hasSplits(mTransactionId);
                if (scheduledTransaction.getOtherTransactionId() != null) {
                    mOtherAccountId = mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId()).getAccountId();
                }
            }
            if (isDuplicate) {
                mTransaction.setDate(Calendar.getInstance().getTime());
                mTransaction.setNumber(null);
                mTransaction.setId(0);
                mTransaction.setConfirmed(false);
                mTransactionId = 0;
            }
        } else {
            mTransaction = new Transaction();
            mOtherAccountId = null;
            int accountId;
            if (getArguments().containsKey(TransactionFragment.ARG_ACCOUNT_ID)) {
                accountId = getArguments().getInt(TransactionFragment.ARG_ACCOUNT_ID);
            } else {
                accountId = PreferencesHelper.getLastUsedAccountId(preferences, mDatabase);
            }
            if (accountId > 0) {
                mTransaction.setAccountId(mDatabase.getAccountDao().get(accountId).getId());
            } else {
                List<Account> accounts = mDatabase.getAccountDao().all();
                if (!accounts.isEmpty()) {
                    mTransaction.setAccountId(accounts.get(0).getId());
                } else {
                    new AlertDialog.Builder(getApplication())
                            .setTitle(R.string.transaction_editor_no_accounts_title)
                            .setMessage(R.string.transaction_editor_no_accounts_message)
                            .setNeutralButton(R.string.dialog_ok, ((dialog, which) -> ((App)getApplication()).getActivity().onBackPressed()))
                            .show();
                }
            }
            mHasSplits = false;
            if (getArguments() != null) {
                if (getArguments().containsKey(TransactionFragment.ARG_DATE)) {
                    mTransaction.setDate((Date) getArguments().getSerializable(TransactionFragment.ARG_DATE));
                    raiseChanged();
                }
                if (getArguments().containsKey(TransactionFragment.ARG_AMOUNT)) {
                    mTransaction.setAmount((BigDecimal) getArguments().getSerializable(TransactionFragment.ARG_AMOUNT));
                    raiseAmountChanged(mTransaction.getAmount());
                    raiseChanged();
                }
            }
        }

//        mAccountData.postValue(mDatabase.getAccountDao().get(mTransaction.getAccountId()));
    }

    public LiveData<Boolean> editMode() {
        return mEditModeData;
    }
}
