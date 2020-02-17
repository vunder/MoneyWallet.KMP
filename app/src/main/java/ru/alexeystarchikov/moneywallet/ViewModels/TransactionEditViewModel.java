package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.math.BigDecimal;
import java.util.ArrayList;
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
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionFragment;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;


public class TransactionEditViewModel extends AndroidViewModel {
    private MutableLiveData<Boolean> mEditModeData = new MutableLiveData<>();

    private MutableLiveData<String> mAccountTextData = new MutableLiveData<>();
    private MutableLiveData<String> mReceiverTextData = new MutableLiveData<>();
    private MutableLiveData<String> mCategoryTextData = new MutableLiveData<>();
    private MutableLiveData<String> mProjectTextData = new MutableLiveData<>();
    private MutableLiveData<String> mAmountTextData = new MutableLiveData<>();
    private MutableLiveData<String> mAccountBalanceTextData = new MutableLiveData<>();
    private MutableLiveData<String> mMemoData = new MutableLiveData<>();
    private MutableLiveData<String> mNumberData = new MutableLiveData<>();
    private MutableLiveData<String> mContactData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mUseLocationData = new MutableLiveData<>();
    private MutableLiveData<Date> mDateData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mIsConfirmedData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mHasChangedData = new MutableLiveData<>();
    private MutableLiveData<List<Split>> mSplitsData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mHasLocationData = new MutableLiveData<>();
    private MutableLiveData<String> mSplitsSumData = new MutableLiveData<>();
    private MutableLiveData<String> mSplitsExtraData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mSplitsExceededData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mSplitsHasExtraData = new MutableLiveData<>();

    private MoneyWalletDatabase mDatabase;
    private int mTransactionId;
    private Transaction mTransaction;
    private Integer mOtherAccountId;
    private Date mDate;
    private BigDecimal mAmount;
    private Account mAccount;
    private Currency mCurrency;
    private Account mOtherAccount;
    private Receiver mReceiver;
    private Category mCategory;
    private Project mProject;
    private String mMemo;
    private String mNumber;
    private String mContact;
    private boolean mConfirmed;
    private boolean mAccountChanged;

    private TransactionLocation mTransactionLocation;
    private Location mLocation;

    private boolean mIsScheduledTransaction;
    private boolean mEditAndExecute;
    private List<Split> mSplits;
    private List<Split> mSplitsToAdd = new ArrayList<>();
    private List<Split> mSplitsToEdit = new ArrayList<>();
    private List<Split> mSplitsToDelete = new ArrayList<>();

    @Inject
    TransactionEditViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        mDatabase = database;
    }

    public void init(int transactionId, boolean isDuplicate, boolean isScheduledTransaction, boolean editAndExecute, Bundle arguments) {
        mAccountChanged = false;
        mTransactionId = transactionId;
        mIsScheduledTransaction = isScheduledTransaction;
        mEditAndExecute = editAndExecute;
        boolean editMode = transactionId > 0 && !isDuplicate && !editAndExecute;
        mEditModeData.postValue(editMode);

        mSplitsToAdd.clear();
        mSplitsToEdit.clear();
        mSplitsToDelete.clear();

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
        if (mTransactionId > 0) {
            if (!isScheduledTransaction) {
                if (!isDuplicate) {
                    mTransactionLocation = mDatabase.getTransactionDao().getLocation(mTransactionId);
                }
                mTransaction = mDatabase.getTransactionDao().get(mTransactionId);
                mSplits = mDatabase.getTransactionDao().getSplits(mTransactionId);
                mAmount = mTransaction.getAmount();
                mMemo = mTransaction.getMemo();
                mNumber = mTransaction.getNumber();
                mDate = mTransaction.getDate();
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
                mSplits = new ArrayList<>();
                mAmount = scheduledTransaction.getAmount();
                mMemo = scheduledTransaction.getMemo();
                mNumber = scheduledTransaction.getNumber();
                mDate = mTransaction.getDate();
                if (scheduledTransaction.getOtherTransactionId() != null) {
                    mOtherAccountId = mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId()).getAccountId();
                }
                //Splits
                List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(mTransactionId);
                for (ScheduledSplit scheduledSplit : scheduledSplits) {
                    Split split = new Split();
                    if (!editAndExecute) {
                        split.setId(scheduledSplit.getId());
                        split.setTransactionId(scheduledSplit.getTransactionId());
                    }
                    split.setAmount(scheduledSplit.getAmount());
                    split.setCategoryId(scheduledSplit.getCategoryId());
                    split.setProjectId(scheduledSplit.getProjectId());
                    split.setMemo(MemoTemplatesHelper.processTemplates(getApplication(), scheduledSplit.getMemo(), scheduledTransaction.getNextPayDate()));
                    mSplits.add(split);
                    if (editAndExecute) {
                        mSplitsToAdd.add(split);
                    }
                }
            }
            if (isDuplicate) {
                mDate = Calendar.getInstance().getTime();
                mTransaction.setDate(mDate);
                mNumber = null;
                mTransaction.setNumber(null);
                mTransaction.setId(0);
                mTransaction.setConfirmed(false);
                mTransactionId = 0;
                for (Split split : mSplits) {
                    split.setId(0);
                    split.setTransactionId(0);
                    mSplitsToAdd.add(split);
                }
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
            mSplits = new ArrayList<>();
            mAmount = BigDecimal.ZERO;
            mDate = Calendar.getInstance().getTime();

            if (arguments.containsKey(TransactionFragment.ARG_DATE)) {
                mDate = (Date) arguments.getSerializable(TransactionFragment.ARG_DATE);
                mTransaction.setDate(mDate);
            }
            if (arguments.containsKey(TransactionFragment.ARG_AMOUNT)) {
                mAmount = (BigDecimal) arguments.getSerializable(TransactionFragment.ARG_AMOUNT);
                mTransaction.setAmount(mAmount);
            }
        }

        if (isScheduledTransaction) {
            mTransactionId = 0;
            mTransaction.setId(mTransactionId);
        }

        mAccount = mDatabase.getAccountDao().get(mTransaction.getAccountId());
        mOtherAccount = mOtherAccountId != null
                ? mDatabase.getAccountDao().get(mOtherAccountId)
                : null;
        mReceiver = mTransaction.getReceiverId() != null
                ? mDatabase.getReceiverDao().get(mTransaction.getReceiverId())
                : null;
        mCategory = mTransaction.getCategoryId() != null
                ? mDatabase.getCategoryDao().get(mTransaction.getCategoryId())
                : null;
        mProject = mTransaction.getProjectId() != null
                ? mDatabase.getProjectDao().get(mTransaction.getProjectId())
                : null;
        mMemo = mTransaction.getMemo();
        mNumber = mTransaction.getNumber();
        mConfirmed = mTransaction.isConfirmed();
        mContact = mTransaction.getContact();

        raiseDate();
        raiseAccount();
        raiseReceiver();
        raiseCategory();
        raiseProject();
        raiseMemo();
        raiseNumber();
        raiseConfirmed();
        raiseContact();
        raiseSplits();

        boolean useLocationByDefault = preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true);
        mUseLocationData.postValue(useLocationByDefault);
        mHasLocationData.postValue(editMode && mTransactionLocation != null && mTransactionLocation.getId() > 0);
    }

    public Account getAccount() {
        return mAccount;
    }

    public LiveData<String> accountText() {
        return mAccountTextData;
    }

    public LiveData<String> accountBalanceText() {
        return mAccountBalanceTextData;
    }

    public LiveData<String> receiverText() {
        return mReceiverTextData;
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

    public Boolean hasSplits() {
        return !mSplits.isEmpty();
    }

    public LiveData<Boolean> hasChanged() {
        return mHasChangedData;
    }

    public LiveData<String> contact() {
        return mContactData;
    }

    public LiveData<Boolean> useLocation() {
        return mUseLocationData;
    }

    public LiveData<String> memo() {
        return mMemoData;
    }

    public LiveData<String> number() {
        return mNumberData;
    }

    public LiveData<Boolean> confirmed() {
        return mIsConfirmedData;
    }

    public LiveData<Boolean> hasLocation() {
        return mHasLocationData;
    }

    public LiveData<String> splitsSum() {
        return mSplitsSumData;
    }

    public LiveData<String> splitsExtra() {
        return mSplitsExtraData;
    }

    public LiveData<Boolean> splitsHasExtra() {
        return mSplitsHasExtraData;
    }

    public LiveData<Boolean> splitsExceeded() {
        return mSplitsExceededData;
    }

    public LiveData<List<Split>> splits() {
        return mSplitsData;
    }

    public Currency getCurrency() {
        return mCurrency;
    }

    public Category getCategory() {
        return mCategory;
    }

    public BigDecimal getAmount() {
        return mAmount;
    }

    public Receiver getReceiver() {
        return mReceiver;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        if (mDate.compareTo(date) == 0)
            return;
        mDate = date;
        mTransaction.setDate(date);
        raiseDate();
        raiseChanged();
    }

    public void setAmount(BigDecimal amount) {
        if (mTransaction.getAmount().compareTo(amount) != 0) {
            mTransaction.setAmount(amount);
            mAmount = amount;
            raiseAmount();
            raiseSplitsSum();
            raiseChanged();
        }
    }

    public void setCategory(Category category) {
        resetSplits();
        if (IntegerUtils.valueChanged(mTransaction.getCategoryId(), category != null ? category.getId() : null)) {
            mTransaction.setCategoryId(category != null ? category.getId() : null);
            mTransaction.setOtherTransactionId(null);
            mOtherAccountId = null;
            mCategory = category;
            raiseCategory();
            raiseChanged();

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

    public void clearCategory() {
        resetSplits();
        if (mCategory == null)
            return;
        mCategory = null;
        mOtherAccount = null;
        mTransaction.setCategoryId(null);
        raiseCategory();
        raiseChanged();
    }

    public void setAccount(Account account) {
        if (IntegerUtils.valueChanged(mTransaction.getAccountId(), account.getId())) {
            mAccountChanged = true;
            mTransaction.setAccountId(account.getId());
            setNumber("");
            mAccount = account;
            raiseAccount();
            raiseSplitsSum();
            raiseChanged();
        }
    }

    public void setNumber(String numberText) {
        if (StringUtils.textChanged(mNumber, numberText)) {
            mNumber = numberText;
            mTransaction.setNumber(numberText);
            raiseNumber();
            raiseChanged();
        }
    }

    public void setReceiver(Receiver receiver) {
        if (IntegerUtils.valueChanged(mTransaction.getReceiverId(), receiver != null ? receiver.getId() : null)) {
            fillDataFromReceiver(receiver);
            mTransaction.setReceiverId(receiver != null ? receiver.getId() : null);
            mReceiver = receiver;
            raiseReceiver();
            raiseChanged();
        }
    }

    public void clearReceiver() {
        if (mReceiver == null)
            return;
        mReceiver = null;
        mTransaction.setReceiverId(null);
        raiseReceiver();
        raiseChanged();
    }

    public void setProject(Project project) {
        resetSplits();
        if (IntegerUtils.valueChanged(mTransaction.getProjectId(), project != null ? project.getId() : null)) {
            mProject = project;
            mTransaction.setProjectId(project != null ? project.getId() : null);
            raiseProject();
            raiseChanged();
        }
    }

    public void clearProject() {
        resetSplits();
        if (mProject == null)
            return;
        mProject = null;
        mTransaction.setProjectId(null);
        raiseProject();
        raiseChanged();
    }

    public void resetSplits() {
        if (mSplits.isEmpty())
            return;

        mSplitsToAdd.clear();
        mSplitsToEdit.clear();
        for (Split split : mSplits) {
            if (split.getId() > 0) {
                mSplitsToDelete.add(split);
            }
        }
        mSplits.clear();

        mProject = null;
        mCategory = null;
        mTransaction.setProjectId(null);
        mTransaction.setCategoryId(null);

        raiseCategory();
        raiseProject();
        raiseSplits();
        raiseChanged();
    }

    public void setContact(String contact) {
        if (StringUtils.textChanged(mContact, contact)) {
            mContact = contact;
            mTransaction.setContact(contact);
            raiseContact();
            raiseChanged();
        }
    }

    public void setUseLocation(boolean useLocation) {
        mUseLocationData.postValue(useLocation);
    }

    public void setOtherAccount(Account otherAccount) {
        Integer id = mOtherAccount != null ? mOtherAccount.getId() : null;
        if (IntegerUtils.valueChanged(id, otherAccount != null ? otherAccount.getId() : null)) {
            mTransaction.setCategoryId(null);
            mCategory = null;
            mOtherAccountId = otherAccount != null ? otherAccount.getId() : null;
            mOtherAccount = otherAccount;
            raiseCategory();
            raiseChanged();
        }
    }

    public void setMemo(String memo) {
        if (StringUtils.textChanged(mMemo, memo)) {
            mMemo = memo != null ? memo.trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            mTransaction.setMemo(mMemo);
            raiseMemo();
            raiseChanged();
        }
    }

    public void setConfirmed(boolean state) {
        if (mConfirmed != state) {
            mConfirmed = state;
            raiseConfirmed();
            raiseChanged();
        }
    }

    public void setLocation(Location location) {
        mLocation = location;
    }

    public void setManualLocation(double latitude, double longitude) {
        if (mTransactionLocation == null) {
            mTransactionLocation = new TransactionLocation();
        }
        mTransactionLocation.setLatitude(latitude);
        mTransactionLocation.setLongitude(longitude);
        mTransactionLocation.setLocationSource(LocationSourceEnum.Manual);
        mHasLocationData.postValue(true);
        raiseChanged();
    }

    public Location getLocation() {
        if (mTransactionLocation != null) {
            Location location = new Location("");
            location.setLatitude(mTransactionLocation.getLatitude());
            location.setLongitude(mTransactionLocation.getLongitude());
            if (mTransactionLocation.getAltitude() != null) {
                location.setAltitude(mTransactionLocation.getAltitude());
            }
            return location;
        }

        return mLocation;
    }

    public void removeLocation() {
        mTransactionLocation = null;
        mHasLocationData.postValue(false);
        raiseChanged();
    }

    public BigDecimal getNewSplitAmount() {
        if (mSplits.isEmpty())
            return BigDecimal.ZERO;

        BigDecimal amount = mAmount;
        for (Split split : mSplits) {
            amount = amount.subtract(split.getAmount());
        }
        return amount;
    }

    public void addSplit(Split split) {
        mCategory = null;
        mProject = null;
        mTransaction.setCategoryId(null);
        mTransaction.setProjectId(null);
        mSplits.add(split);
        mSplitsToAdd.add(split);
        raiseSplits();
        raiseCategory();
        raiseProject();
        raiseChanged();
    }

    public void addSplits(List<Split> splits) {
        mCategory = null;
        mProject = null;
        mTransaction.setCategoryId(null);
        mTransaction.setProjectId(null);
        mSplits.addAll(splits);
        mSplitsToAdd.addAll(splits);
        raiseSplits();
        raiseCategory();
        raiseProject();
        raiseChanged();
    }

    public void editSplit(Split sourceSplit, Split updatedSplit) {
        sourceSplit.setCategoryId(updatedSplit.getCategoryId());
        sourceSplit.setProjectId(updatedSplit.getProjectId());
        sourceSplit.setAmount(updatedSplit.getAmount());
        sourceSplit.setMemo(updatedSplit.getMemo());
        if (sourceSplit.getId() > 0) {
            boolean found = false;
            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                if (sourceSplit.getId() == mSplitsToEdit.get(i).getId()) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                mSplitsToEdit.add(updatedSplit);
            }
        }
        raiseSplitsSum();
    }

    public void deleteSplit(Split split) {
        if (split.getId() == 0) {
            //Deleting added split
            for (int i = 0; i < mSplitsToAdd.size(); ++i) {
                Split s = mSplitsToAdd.get(i);
                if (!IntegerUtils.valueChanged(s.getCategoryId(), split.getCategoryId()) &&
                        !IntegerUtils.valueChanged(s.getProjectId(), split.getProjectId()) &&
                        mSplitsToAdd.get(i).getAmount().compareTo(split.getAmount()) == 0 &&
                        !StringUtils.textChanged(s.getMemo(), split.getMemo())) {
                    mSplitsToAdd.remove(i);
                    break;
                }
            }
        } else {
            //Deleting existing split. Trying to find it in "edit-list"
            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                if (mSplitsToEdit.get(i).getId() == split.getId()) {
                    mSplitsToEdit.remove(i);
                    break;
                }
            }
            mSplitsToDelete.add(split);
        }
        mSplits.remove(split);
        raiseSplits();
        raiseCategory();
        raiseProject();
        raiseChanged();
    }

    private void raiseChanged() {
        mHasChangedData.postValue(true);
    }

    private void raiseDate() {
        mDateData.postValue(mDate);
    }

    private void raiseReceiver() {
        if (mReceiver != null) {
            mReceiverTextData.postValue(mReceiver.getName());
        } else {
            mReceiverTextData.postValue(getApplication().getString(R.string.EmptyText));
        }
    }

    private void raiseCategory() {
        if (mCategory != null) {
            mCategoryTextData.postValue(mCategory.getFullName());
        } else if (mOtherAccount != null) {
            mCategoryTextData.postValue(String.format("[%s]", mOtherAccount.getName()));
        } else if (!mSplits.isEmpty()) {
            mCategoryTextData.postValue(getApplication().getString(R.string.SplitText));
        } else {
            mCategoryTextData.postValue(getApplication().getString(R.string.EmptyText));
        }
    }

    private void raiseProject() {
        if (mProject != null) {
            mProjectTextData.postValue(mProject.getFullName());
        } else if (!mSplits.isEmpty()) {
            mProjectTextData.postValue(getApplication().getString(R.string.SplitText));
        } else {
            mProjectTextData.postValue(getApplication().getString(R.string.EmptyText));
        }
    }

    private void raiseAmount() {
        if (mCurrency != null) {
            mAmountTextData.postValue(mCurrency.amountToText(mAmount));
        }
    }

    private void raiseAccount() {
        mCurrency = mDatabase.getCurrencyDao().getForAccount(mAccount.getId());
        if (mCurrency == null) {
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
        }
        raiseAmount();
        mAccountTextData.postValue(mAccount.getName());
        if (mAccount.getBalance() == null) {
            double balance = mDatabase.getAccountDao().getBalance(mAccount.getId());
            mAccount.setBalance(BigDecimal.valueOf(balance));
            mDatabase.getAccountDao().update(mAccount);
        }
        if (mCurrency != null) {
            mAccountBalanceTextData.postValue(mCurrency.amountToText(mAccount.getBalance()));
        }
    }

    private void raiseMemo() {
        mMemoData.postValue(
                mMemo != null
                        ? mMemo.trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n")
                        : ""
        );
    }

    private void raiseNumber() {
        mNumberData.postValue(mNumber);
    }

    private void raiseConfirmed() {
        mIsConfirmedData.postValue(mConfirmed);
    }

    private void raiseContact() {
        mContactData.postValue(mContact);
    }

    private void raiseSplits() {
        mSplitsData.postValue(mSplits);
        raiseSplitsSum();
    }

    public void generateNumber() {
        setNumber(getNextNumber());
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

    private void fillDataFromReceiver(Receiver receiver) {
        if (mTransaction.getReceiverId() == null && mTransactionId == 0 && !mIsScheduledTransaction) {
            Transaction transaction = mDatabase.getTransactionDao().getLatestTransactionForReceiver(receiver.getId());
            if (transaction != null) {
                //Account
                if (!mAccountChanged) {
                    Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
                    if (mTransaction.getAccountId() != account.getId()) {
                        setNumber("");
                    }
                    setAccount(account);
                    raiseAccount();
                }
                //Amount
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) == 0) {
                    setAmount(transaction.getAmount());
                }

                boolean interrupt = mTransaction.getCategoryId() != null || mOtherAccountId != null || mTransaction.getProjectId() != null || (mTransaction.getContact() != null && !StringUtils.isEmpty(mTransaction.getContact())) || (mTransaction.getMemo() != null && !StringUtils.isEmpty(mTransaction.getMemo()));
                if (!interrupt) {
                    if (!hasSplits()) {
                        //Category
                        if (transaction.getCategoryId() != null && mTransaction.getCategoryId() == null) {
                            Category category = mDatabase.getCategoryDao().get(transaction.getCategoryId());
                            setCategory(category);
                            if (PreferenceManager.getDefaultSharedPreferences(getApplication())
                                    .getBoolean("auto_correct_amount", true)) {
                                if (category.isIncome()) {
                                    setAmount(mAmount.abs());
                                } else {
                                    setAmount(mAmount.abs().negate());
                                }
                            }
                        } else if (transaction.getOtherTransactionId() != null && mOtherAccountId == null) {
                            Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
                            Account account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                            setOtherAccount(account);
                        }
                        //Project
                        if (mTransaction.getProjectId() == null && transaction.getProjectId() != null) {
                            Project project = mDatabase.getProjectDao().get(transaction.getProjectId());
                            setProject(project);
                        }
                        //Splits
                        List<Split> splits = mDatabase.getTransactionDao().getSplits(transaction.getId());
                        if (!splits.isEmpty()) {
                            resetSplits();
                            addSplits(splits);
                        }
                    }
                    //Memo
                    if (transaction.getMemo() != null && !StringUtils.isEmpty(transaction.getMemo())) {
                        setMemo(transaction.getMemo());
                    }
                    //Contact
                    if (transaction.getContact() != null && !StringUtils.isEmpty(transaction.getContact())) {
                        setContact(transaction.getContact());
                    }
                }
            }
        }
    }

    private void raiseSplitsSum() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Split split : mSplits) {
            sum = sum.add(split.getAmount());
        }
        if (mCurrency != null) {
            mSplitsSumData.postValue(mCurrency.amountToText(sum));
            //Calculating extra
            BigDecimal extra = mAmount.subtract(sum);
            mSplitsExtraData.postValue(mCurrency.amountToText(extra.abs()));
            boolean exceeded = (mAmount.compareTo(BigDecimal.ZERO) > 0 && extra.compareTo(BigDecimal.ZERO) < 0)
                    || (mAmount.compareTo(BigDecimal.ZERO) < 0 && extra.compareTo(BigDecimal.ZERO) > 0);
            mSplitsExceededData.postValue(exceeded);
            mSplitsHasExtraData.postValue(!mSplits.isEmpty() && extra.compareTo(BigDecimal.ZERO) != 0);
        }
    }
}
