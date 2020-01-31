package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionFragment;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionEditViewModel extends AndroidViewModel {
    private MutableLiveData<Boolean> mEditModeData = new MutableLiveData<>();

    private MutableLiveData<String> mAccountTextData = new MutableLiveData<>();
    private MutableLiveData<String> mCategoryTextData = new MutableLiveData<>();
    private MutableLiveData<String> mProjectTextData = new MutableLiveData<>();
    private MutableLiveData<String> mAmountTextData = new MutableLiveData<>();
    private MutableLiveData<String> mAccountBalanceTextData = new MutableLiveData<>();

    private MutableLiveData<Account> mAccountData = new MutableLiveData<>();
    private MutableLiveData<Receiver> mReceiverData = new MutableLiveData<>();
    private MutableLiveData<Category> mCategoryData = new MutableLiveData<>();
    private MutableLiveData<Project> mProjectData = new MutableLiveData<>();
    private MutableLiveData<Date> mDateData = new MutableLiveData<>();
    private MutableLiveData<BigDecimal> mAmountData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mHasChangedData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mHasSplitsData = new MutableLiveData<>();
    private MutableLiveData<String> mNumberData = new MutableLiveData<>();
    private MutableLiveData<String> mContactData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mUseLocationData = new MutableLiveData<>();
    private MutableLiveData<Account> mOtherAccountData = new MutableLiveData<>();
    private MoneyWalletDatabase mDatabase;
    private int mTransactionId;
    private List<Split> mSplits;
    private Transaction mTransaction;
    private Integer mOtherAccountId;

    @Inject
    TransactionEditViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        mDatabase = database;
    }

    public void init(int transactionId, boolean isDuplicate, boolean isScheduledTransaction, boolean editAndExecute, Bundle arguments) {
        mTransactionId = transactionId;
        boolean editMode = transactionId > 0 && !isDuplicate && !editAndExecute;
        mEditModeData.postValue(editMode);

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
        boolean mHasSplits;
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
            if (arguments.containsKey(TransactionFragment.ARG_ACCOUNT_ID)) {
                accountId = arguments.getInt(TransactionFragment.ARG_ACCOUNT_ID);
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
                            .setNeutralButton(R.string.dialog_ok, ((dialog, which) -> ((App) getApplication()).getActivity().onBackPressed()))
                            .show();
                }
            }
            mHasSplits = false;

            if (arguments.containsKey(TransactionFragment.ARG_DATE)) {
                mTransaction.setDate((Date) arguments.getSerializable(TransactionFragment.ARG_DATE));
            }
            if (arguments.containsKey(TransactionFragment.ARG_AMOUNT)) {
                mTransaction.setAmount((BigDecimal) arguments.getSerializable(TransactionFragment.ARG_AMOUNT));
            }
        }
        mDateData.postValue(mTransaction.getDate());
        mAccountData.postValue(mDatabase.getAccountDao().get(mTransaction.getAccountId()));
        mOtherAccountData.postValue(mOtherAccountId != null ? mDatabase.getAccountDao().get(mOtherAccountId) : null);
        mCategoryData.postValue(mTransaction.getCategoryId() != null ? mDatabase.getCategoryDao().get(mTransaction.getCategoryId()) : null);
        mAmountData.postValue(mTransaction.getAmount());
        mHasSplitsData.postValue(mHasSplits);
        mNumberData.postValue(mTransaction.getNumber());
        mReceiverData.postValue(mTransaction.getReceiverId() != null ? mDatabase.getReceiverDao().get(mTransaction.getReceiverId()) : null);
        mProjectData.postValue(mTransaction.getProjectId() != null ? mDatabase.getProjectDao().get(mTransaction.getProjectId()) : null);
        mContactData.postValue(mTransaction.getContact());
        boolean useLocationByDefault = preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true);
        mUseLocationData.postValue(useLocationByDefault);
    }

    public LiveData<String> accountText() {
        return mAccountTextData;
    }

    public LiveData<String> accountBalanceText() {
        return mAccountBalanceTextData;
    }

    public LiveData<String> categoryText() {
        return mCategoryTextData;
    }

    public LiveData<String> projectText() {
        return mProjectTextData;
    }

    public LiveData<String> amountText() {
        return mAmountTextData;
    }

    public LiveData<Boolean> editMode() {
        return mEditModeData;
    }

    public LiveData<Date> date() {
        return mDateData;
    }

    public LiveData<Account> account() {
        return mAccountData;
    }

    public LiveData<BigDecimal> amount() {
        return mAmountData;
    }

    public LiveData<Category> category() {
        return mCategoryData;
    }

    public LiveData<Boolean> hasSplits() {
        return mHasSplitsData;
    }

    public LiveData<Boolean> hasChanged() {
        return mHasChangedData;
    }

    public LiveData<Receiver> receiver() {
        return mReceiverData;
    }

    public LiveData<Project> project() {
        return mProjectData;
    }

    public LiveData<String> contact() {
        return mContactData;
    }

    public LiveData<Boolean> useLocation() {
        return mUseLocationData;
    }

    public LiveData<Account> otherAccount() {
        return mOtherAccountData;
    }

    public void setDate(Date date) {
        if (date.compareTo(mTransaction.getDate()) != 0) {
            mTransaction.setDate(date);
            mDateData.postValue(date);
            mHasChangedData.postValue(true);
        }
    }

    public void setAmount(BigDecimal amount) {
        if (mTransaction.getAmount().compareTo(amount) != 0) {
            mTransaction.setAmount(amount);
            mAmountData.postValue(amount);
            mHasChangedData.postValue(true);
        }
    }

    public void setCategory(Category category) {
        if (IntegerUtils.valueChanged(mTransaction.getCategoryId(), category != null ? category.getId() : null)) {
            mTransaction.setCategoryId(category != null ? category.getId() : null);
            mTransaction.setOtherTransactionId(null);
            mOtherAccountId = null;
            mCategoryData.postValue(category);
            mHasChangedData.postValue(true);

            if (category != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
                if (preferences.getBoolean("auto_correct_amount", true)) {
                    if (category.isIncome()) {
                        setAmount(mTransaction.getAmount().abs());
                    } else {
                        setAmount(mTransaction.getAmount().abs().negate());
                    }
                }
            }
        }
    }

    public void setAccount(Account account) {
        if (IntegerUtils.valueChanged(mTransaction.getAccountId(), account.getId())) {
            mTransaction.setAccountId(account.getId());
            setNumber("");

            //updating last used account
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
            preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, account.getId()).apply();

            mAccountData.postValue(account);
            mAmountData.postValue(mTransaction.getAmount());
            mHasChangedData.postValue(true);
        }
    }

    public void setNumber(String numberText) {
        if (StringUtils.textChanged(mTransaction.getNumber(), numberText)) {
            mTransaction.setNumber(numberText);
            mNumberData.postValue(numberText);
            mHasChangedData.postValue(true);
        }
    }

    public void setReceiver(Receiver receiver) {
        if (IntegerUtils.valueChanged(mTransaction.getReceiverId(), receiver != null ? receiver.getId() : null)) {
            mTransaction.setReceiverId(receiver != null ? receiver.getId() : null);
            mReceiverData.postValue(receiver);
            mHasChangedData.postValue(true);
        }
    }

    public void setProject(Project project) {
        if (IntegerUtils.valueChanged(mTransaction.getProjectId(), project != null ? project.getId() : null)) {
            mTransaction.setProjectId(project != null ? project.getId() : null);
            mProjectData.postValue(project);
            mHasChangedData.postValue(true);
        }
    }

    public void setHasSplits(boolean hasSplits) {
        if (hasSplits) {
            mTransaction.setProjectId(null);
            mTransaction.setCategoryId(null);
        }
        mHasSplitsData.postValue(hasSplits);
        mHasChangedData.postValue(true);
    }

    public void setContact(String contact) {
        if (StringUtils.textChanged(mTransaction.getContact(), contact)) {
            mTransaction.setContact(contact);
            mHasChangedData.postValue(true);
        }
    }

    public void setUseLocation(boolean useLocation) {
        mUseLocationData.postValue(useLocation);
    }

    public void setOtherAccount(Account otherAccount) {
        Account v = mOtherAccountData.getValue();
        Integer id = v != null ? v.getId() : null;
        if (IntegerUtils.valueChanged(id, otherAccount != null ? otherAccount.getId() : null)) {
            mOtherAccountData.postValue(otherAccount);
            mTransaction.setCategoryId(null);
            mOtherAccountId = otherAccount.getId();
            mHasChangedData.postValue(true);
        }
    }

    public void generateNumber() {
        mTransaction.setNumber(getNextNumber());
        mHasChangedData.postValue(true);
    }

    private String getNextNumber() {
        String numberText = mDatabase.getTransactionDao().getLatestNumber(mTransaction.getAccountId());
        if (numberText != null && !StringUtils.isEmpty(numberText)) {
            try {
                int number = Integer.parseInt(numberText) + 1;
                return String.format(Locale.getDefault(), "%d", number);
            } catch (NumberFormatException ignored) {
            }
        }
        return numberText;
    }
}
