package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.preference.PreferenceManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Single;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Dialogs.CurrencyTransferDialogFragment;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.models.ScheduleType;
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.Split;
import ru.alexeystarchikov.moneywallet.models.Tag;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionImage;
import ru.alexeystarchikov.moneywallet.models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionFragment;
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScheduledTransactionHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair;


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

    //Should start GPS tracking
    private MutableLiveData<Boolean> canTrackLocationData = new MutableLiveData<>();
    //Transaction location switch state
    private MutableLiveData<Boolean> transactionLocationData = new MutableLiveData<>();
    //Does transaction have location data or not
    private MutableLiveData<Boolean> hasLocationData = new MutableLiveData<>();
    //Able to change location manually
    private MutableLiveData<Boolean> canChangeLocationData = new MutableLiveData<>();

    private MutableLiveData<Date> mDateData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mIsConfirmedData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mHasChangedData = new MutableLiveData<>();
    private MutableLiveData<List<Split>> mSplitsData = new MutableLiveData<>();
    private MutableLiveData<List<TransactionImage>> mImagesData = new MutableLiveData<>();
    private MutableLiveData<List<String>> tagsData = new MutableLiveData<>();
    private MutableLiveData<String> mSplitsSumData = new MutableLiveData<>();
    private MutableLiveData<String> mSplitsExtraData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mSplitsExceededData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mSplitsHasExtraData = new MutableLiveData<>();

    private MoneyWalletDatabase mDatabase;
    private EventBus eventBus;
    private boolean isEditMode;
    private int mTransactionId;
    private Date mDate;
    private BigDecimal mAmount = BigDecimal.ZERO;
    private BigDecimal mOtherAmount;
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
    private boolean mIsDuplicate;
    private List<Split> mSplits = new ArrayList<>();
    private List<Split> mSplitsToAdd = new ArrayList<>();
    private List<Split> mSplitsToEdit = new ArrayList<>();
    private List<Split> mSplitsToDelete = new ArrayList<>();
    private List<TransactionImage> images;
    private List<TransactionImage> images2Add = new ArrayList<>();
    private List<TransactionImage> images2Delete = new ArrayList<>();
    private List<String> tags;

    @Inject
    TransactionEditViewModel(Application application, MoneyWalletDatabase database, EventBus eventBus) {
        super(application);
        mDatabase = database;
        this.eventBus = eventBus;
    }

    public void init(int transactionId, boolean isDuplicate, boolean isScheduledTransaction, boolean editAndExecute, Bundle arguments) {
        mHasChangedData.postValue(false);
        mAccountChanged = false;
        mTransactionId = transactionId;
        mIsScheduledTransaction = isScheduledTransaction;
        mIsDuplicate = isDuplicate;
        mEditAndExecute = editAndExecute;
        isEditMode = transactionId > 0 && !isDuplicate && !editAndExecute;
        mEditModeData.postValue(isEditMode);

        mSplitsToAdd.clear();
        mSplitsToEdit.clear();
        mSplitsToDelete.clear();
        images2Add.clear();
        images2Delete.clear();

        Transaction transaction;

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
        if (mTransactionId > 0) {
            if (!isScheduledTransaction) {
                if (!isDuplicate) {
                    mTransactionLocation = mDatabase.getTransactionDao().getLocation(mTransactionId);
                }
                transaction = mDatabase.getTransactionDao().get(mTransactionId);
                mSplits = mDatabase.getTransactionDao().getSplits(mTransactionId);
                if (transaction.getOtherTransactionId() != null) {
                    Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
                    if (otherTransaction != null) {
                        mOtherAccount = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                    } else {
                        mOtherAccount = mDatabase.getAccountDao().all().get(0);
                    }
                }
                images = readImages(mTransactionId);
                tags = mDatabase.getTagDao().getTags(mTransactionId);
            } else {
                ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
                transaction = new Transaction();
                if (!editAndExecute) {
                    transaction.setId(mTransactionId);
                }
                transaction.setReceiverId(scheduledTransaction.getReceiverId());
                transaction.setDate(editAndExecute
                        ? Calendar.getInstance(Locale.getDefault()).getTime()
                        : scheduledTransaction.getDate());
                transaction.setAccountId(scheduledTransaction.getAccountId());
                transaction.setAmount(scheduledTransaction.getAmount());
                transaction.setCategoryId(scheduledTransaction.getCategoryId());
                transaction.setProjectId(scheduledTransaction.getProjectId());
                transaction.setConfirmed(scheduledTransaction.isConfirmed());
                if (scheduledTransaction.isGenerateNumber()) {
                    transaction.setNumber(getNextNumber(transaction.getAccountId()));
                }
                transaction.setMemo(editAndExecute
                        ? MemoTemplatesHelper.processTemplates(getApplication(), scheduledTransaction.getMemo(), transaction.getDate())
                        : scheduledTransaction.getMemo());
                transaction.setContact(scheduledTransaction.getContact());
                transaction.setOtherTransactionId(scheduledTransaction.getOtherTransactionId());
                mSplits = new ArrayList<>();
                if (scheduledTransaction.getOtherTransactionId() != null) {
                    mOtherAccount = mDatabase.getAccountDao().get(
                            mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId()).getAccountId()
                    );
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
                images = new ArrayList<>();
                tags = new ArrayList<>();
                //Recurring options
                mScheduleType = scheduledTransaction.getType();
                mRepeatPeriod = scheduledTransaction.getRepeatPeriod();
                mRepeatCount = scheduledTransaction.getRepeatCount();
                mNextPayDate = scheduledTransaction.getNextPayDate();
                mPayedCount = scheduledTransaction.getPayedCount();
                mBusinessDaysOnly = scheduledTransaction.isBusinessDaysOnly();
                mExecuteAutomatically = scheduledTransaction.isExecuteAutomatically();
                mGenerateNumber = scheduledTransaction.isGenerateNumber();
            }
            if (isDuplicate) {
                transaction.setDate(Calendar.getInstance(Locale.getDefault()).getTime());
                transaction.setNumber(null);
                transaction.setId(0);
                transaction.setConfirmed(false);
                mTransactionId = 0;
                for (Split split : mSplits) {
                    split.setId(0);
                    split.setTransactionId(0);
                    mSplitsToAdd.add(split);
                }
                for (TransactionImage image : images) {
                    image.setId(0);
                    image.setTransactionId(0);
                    images2Add.add(image);
                }
                if (mIsScheduledTransaction) {
                    mPayedCount = 0;
                }
            }
        } else {
            transaction = new Transaction();
            mOtherAccount = null;
            int accountId;
            if (arguments.containsKey(TransactionFragment.Companion.getARG_ACCOUNT_ID())) {
                accountId = arguments.getInt(TransactionFragment.Companion.getARG_ACCOUNT_ID());
            } else {
                accountId = PreferencesHelper.getLastUsedAccountId(preferences, mDatabase);
            }
            if (accountId > 0) {
                transaction.setAccountId(mDatabase.getAccountDao().get(accountId).getId());
            } else {
                List<Account> accounts = mDatabase.getAccountDao().all();
                if (!accounts.isEmpty()) {
                    transaction.setAccountId(accounts.get(0).getId());
                } else {
                    new AlertDialog.Builder(getApplication())
                            .setTitle(R.string.transaction_editor_no_accounts_title)
                            .setMessage(R.string.transaction_editor_no_accounts_message)
                            .setNeutralButton(R.string.dialog_ok, ((dialog, which) -> ((App) getApplication()).getActivity().onBackPressed()))
                            .show();
                }
            }
            mSplits = new ArrayList<>();
            images = new ArrayList<>();
            tags = new ArrayList<>();
            transaction.setAmount(BigDecimal.ZERO);
            transaction.setDate(Calendar.getInstance(Locale.getDefault()).getTime());

            if (arguments.containsKey(TransactionFragment.Companion.getARG_DATE())) {
                Object value = arguments.getSerializable(TransactionFragment.Companion.getARG_DATE());
                if (value != null) {
                    transaction.setDate((Date) value);
                }
            }
            if (arguments.containsKey(TransactionFragment.Companion.getARG_AMOUNT())) {
                Object value = arguments.getSerializable(TransactionFragment.Companion.getARG_AMOUNT());
                if (value != null) {
                    transaction.setAmount((BigDecimal) value);
                }
            }
            if (arguments.containsKey(TransactionFragment.Companion.getARG_RECEIPT_INFO())) {
                raiseChanged();
            }

            if (mIsScheduledTransaction) {
                mScheduleType = ScheduleType.Once;
                mNextPayDate = mDate;
            }
        }

        if (isScheduledTransaction) {
            transaction.setId(0);
        }

        mDate = transaction.getDate();

        mAccount = mDatabase.getAccountDao().get(transaction.getAccountId());
        mReceiver = transaction.getReceiverId() != null
                ? mDatabase.getReceiverDao().get(transaction.getReceiverId())
                : null;
        mCategory = transaction.getCategoryId() != null
                ? mDatabase.getCategoryDao().get(transaction.getCategoryId())
                : null;
        mProject = transaction.getProjectId() != null
                ? mDatabase.getProjectDao().get(transaction.getProjectId())
                : null;
        mMemo = transaction.getMemo();
        mNumber = transaction.getNumber();
        mConfirmed = transaction.isConfirmed();
        mContact = transaction.getContact();
        mAmount = transaction.getAmount();
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = mDatabase.getTransactionDao().getOther(transaction.getOtherTransactionId());
            mOtherAmount = otherTransaction != null ? otherTransaction.getAmount() : mAmount.negate();
        } else {
            mOtherAmount = mAmount.negate();
        }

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
        raiseImages();
        raiseTags();
        if (mIsScheduledTransaction) {
            raiseScheduleType();
            raiseRepeatCount();
            raiseRepeatPeriod();
            raiseBusinessDaysOnly();
            raiseExecuteAutomatically();
            raiseGenerateNumber();
            updateNextPayDate();
        }

        boolean useLocationByDefault = preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true);
        canTrackLocationData.postValue(useLocationByDefault && !isEditMode && !isScheduledMode());
        transactionLocationData.postValue(useLocationByDefault);
        boolean hasLocation = mTransactionLocation != null && mTransactionLocation.getId() > 0;
        hasLocationData.postValue(isEditMode && hasLocation);
        canChangeLocationData.postValue(!isScheduledMode() && ((!isEditMode && useLocationByDefault) || (isEditMode && hasLocation)));
    }

    public void initFromTransaction(Transaction transaction, List<String> tags) {
        mConfirmed = transaction.isConfirmed();
        raiseConfirmed();

        mCategory = mDatabase.getCategoryDao().get(transaction.getCategoryId());
        mOtherAccount = null;
        raiseCategory();

        mReceiver = mDatabase.getReceiverDao().get(transaction.getReceiverId());
        raiseReceiver();

        mProject = mDatabase.getProjectDao().get(transaction.getProjectId());
        raiseProject();

        mMemo = removeLineBreaks(transaction.getMemo());
        raiseMemo();

        mAmount = transaction.getAmount();
        raiseAmount();

        mAccount = mDatabase.getAccountDao().get(transaction.getAccountId());
        raiseAccount();

        this.tags = tags != null ? tags : new ArrayList<>();
        raiseTags();

        if (mSplits == null)
            mSplits = new ArrayList<>();
    }

    public Transaction asTransaction() {
        Transaction transaction = new Transaction();
        transaction.setId(mTransactionId);
        transaction.setAccountId(mAccount.getId());
        transaction.setAmount(mAmount);
        transaction.setCategoryId(mCategory != null ? mCategory.getId() : null);
        transaction.setProjectId(mProject != null ? mProject.getId() : null);
        transaction.setReceiverId(mReceiver != null ? mReceiver.getId() : null);
        transaction.setMemo(mMemo);
        transaction.setConfirmed(mConfirmed);
        return transaction;
    }

    public Account getAccount() {
        return mAccount;
    }

    public Account getOtherAccount() {
        return mOtherAccount;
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

    public LiveData<Boolean> canTrackLocation() {
        return canTrackLocationData;
    }

    public LiveData<Boolean> transactionLocation() {
        return transactionLocationData;
    }

    public LiveData<Boolean> hasLocation() {
        return hasLocationData;
    }

    public LiveData<Boolean> canChangeLocation() {
        return canChangeLocationData;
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

    public LiveData<List<TransactionImage>> images() {
        return mImagesData;
    }

    public LiveData<List<String>> tags() {
        return tagsData;
    }

    public Currency getCurrency() {
        if (mCurrency == null) {
            refreshCurrentCurrency();
        }
        return mCurrency;
    }

    public Category getCategory() {
        return mCategory;
    }

    public Project getProject() {
        return mProject;
    }

    public BigDecimal getAmount() {
        return mAmount != null
                ? mAmount
                : BigDecimal.ZERO;
    }

    public Receiver getReceiver() {
        return mReceiver;
    }

    public Date getDate() {
        return mDate;
    }

    public List<String> getTags() {
        return tags;
    }

    public boolean isScheduledMode() {
        return mIsScheduledTransaction && !mEditAndExecute;
    }

    public boolean isEditMode() {
        return isEditMode;
    }

    public void setDate(Date date) {
        if (mDate.compareTo(date) == 0)
            return;

        mDate = date;
        updateNextPayDate();
        raiseDate();
        raiseChanged();
    }

    public void setAmount(BigDecimal amount) {
        if (mAmount != null && mAmount.compareTo(amount) != 0) {
            mAmount = amount;
            if (mAmount.abs().compareTo(mOtherAmount.abs()) == 0) {
                mOtherAmount = amount.negate();
            }
            raiseAmount();
            raiseSplitsSum();
            raiseChanged();
        }
    }

    private void setOtherAmount(BigDecimal amount) {
        if (mOtherAmount.compareTo(amount) != 0) {
            mOtherAmount = amount;
            raiseChanged();
        }
    }

    public void setCategory(Category category) {
        resetSplits();
        if (IntegerUtils.valueChanged(mCategory != null ? mCategory.getId() : null, category != null ? category.getId() : null)) {
            mOtherAccount = null;
            mCategory = category;
            raiseCategory();
            raiseChanged();

            if (category != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
                if (preferences.getBoolean("auto_correct_amount", true)) {
                    if (category.isIncome()) {
                        setAmount(mAmount.abs());
                    } else {
                        setAmount(mAmount.abs().negate());
                    }
                }
            }
        }
    }

    public void clearCategory() {
        resetSplits();
        if (mCategory == null && mOtherAccount == null)
            return;
        mCategory = null;
        mOtherAccount = null;
        raiseCategory();
        raiseChanged();
    }

    public void setAccount(Account account) {
        if (IntegerUtils.valueChanged(mAccount.getId(), account.getId())) {
            mAccountChanged = true;
            mAccount = account;
            setNumber("");
            raiseAccount();
            raiseSplitsSum();
            raiseChanged();
        }
    }

    public void setNumber(String numberText) {
        if (StringUtils.textChanged(mNumber, numberText)) {
            mNumber = numberText;
            raiseNumber();
            raiseChanged();
        }
    }

    public void setReceiver(Receiver receiver) {
        if (IntegerUtils.valueChanged(mReceiver != null ? mReceiver.getId() : null, receiver != null ? receiver.getId() : null)) {
            fillDataFromReceiver(receiver);
            mReceiver = receiver;
            raiseReceiver();
            raiseChanged();
        }
    }

    public void clearReceiver() {
        if (mReceiver == null)
            return;

        mReceiver = null;
        raiseReceiver();
        raiseChanged();
    }

    public void setProject(Project project) {
        resetSplits();
        if (IntegerUtils.valueChanged(mProject != null ? mProject.getId() : null, project != null ? project.getId() : null)) {
            mProject = project;
            raiseProject();
            raiseChanged();
        }
    }

    public void clearProject() {
        resetSplits();
        if (mProject == null)
            return;

        mProject = null;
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

        raiseCategory();
        raiseProject();
        raiseSplits();
        raiseChanged();
    }

    public void setContact(String contact) {
        if (StringUtils.textChanged(mContact, contact)) {
            mContact = contact;
            raiseContact();
            raiseChanged();
        }
    }

    public void setTransactionLocation(boolean useLocation) {
        boolean prevValue = transactionLocationData.getValue() != null && transactionLocationData.getValue();
        if (prevValue != useLocation) {
            transactionLocationData.postValue(useLocation);
            canTrackLocationData.postValue(!isEditMode && useLocation);
            if (!isEditMode) {
                canChangeLocationData.postValue(useLocation);
            }
        }
    }

    public void setOtherAccount(Account otherAccount) {
        Integer id = mOtherAccount != null ? mOtherAccount.getId() : null;
        if (IntegerUtils.valueChanged(id, otherAccount != null ? otherAccount.getId() : null)) {
            mCategory = null;
            mOtherAccount = otherAccount;
            raiseCategory();
            raiseChanged();
        }
    }

    public void setMemo(String memo) {
        if (StringUtils.textChanged(mMemo, removeLineBreaks(memo))) {
            mMemo = removeLineBreaks(memo);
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
        if (mLocation == null && location != null)
            canChangeLocationData.postValue(canChangeLocationData.getValue());
        mLocation = location;
    }

    public void setManualLocation(double latitude, double longitude) {
        if (mTransactionLocation == null) {
            mTransactionLocation = new TransactionLocation();
        }
        mTransactionLocation.setLatitude(latitude);
        mTransactionLocation.setLongitude(longitude);
        mTransactionLocation.setLocationSource(LocationSourceEnum.Manual);
        hasLocationData.postValue(true);
        raiseChanged();
    }

    public boolean hasNoFixedLocation() {
        return mTransactionLocation == null;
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
        hasLocationData.postValue(false);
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
        mSplits.addAll(splits);
        mSplitsToAdd.addAll(splits);
        raiseSplits();
        raiseCategory();
        raiseProject();
        raiseChanged();
    }

    public void editSplit(Split sourceSplit, Split updatedSplit) {
        if (!sourceSplit.equals(updatedSplit)) {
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
                    mSplitsToEdit.add(sourceSplit);
                }
            }
            raiseSplits();
            raiseChanged();
        }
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

    public void addImage(byte[] bytes) {
        TransactionImage image = new TransactionImage();
        image.setImage(bytes);
        images.add(image);
        images2Add.add(image);
        raiseImages();
        raiseChanged();
    }

    public void deleteImages(List<TransactionImage> images) {
        for (TransactionImage image : images) {
            this.images.remove(image);
            images2Add.remove(image);
            if (image.getId() > 0) {
                images2Delete.add(image);
            }
        }
        raiseImages();
        raiseChanged();
    }

    public void setTags(List<String> value) {
        if (this.tags != null && value != null && Arrays.equals(this.tags.toArray(), value.toArray()))
            return;

        this.tags = value != null ? value : new ArrayList<>();
        raiseTags();
        raiseChanged();
    }

    public Single<Boolean> save() {
        //checking canSave
        if (!canSave()) {
            return Single.just(false);
        }

        //Checking for currency transfer
        if (mOtherAccount != null) {
            Currency otherCurrency = mDatabase.getCurrencyDao().get(mOtherAccount.getCurrencyId());
            if (mCurrency.getId() != otherCurrency.getId()) {
                return CurrencyTransferDialogFragment.Companion.transfer(((FragmentActivity) ((App) getApplication()).getActivity()).getSupportFragmentManager(), mAmount, mCurrency.getId(), otherCurrency.getId())
                        .doOnSuccess(this::setOtherAmount)
                        .toSingle()
                        .map(x -> x.compareTo(BigDecimal.ZERO) != 0)
                        .doOnSuccess(x -> processSave())
                        .onErrorResumeWith(Single.just(false));
            }
        }

        processSave();

        return Single.just(true);
    }

    private boolean canSave() {
        if (mAmount.compareTo(BigDecimal.ZERO) == 0)
            return false;

        //Checking scheduled parameters
        if (mIsScheduledTransaction && !mEditAndExecute) {
            boolean correct = false;
            if (mScheduleType == ScheduleType.EveryDaysOfWeek) {
                if (mRepeatPeriod != null) {
                    for (int i = 0; i < 7; ++i) {
                        int shift = 1 << i;
                        if ((mRepeatPeriod & shift) != 0) {
                            correct = true;
                            break;
                        }
                    }
                }
            } else {
                boolean isPeriodic = mScheduleType == ScheduleType.EveryNDays
                        || mScheduleType == ScheduleType.EveryNWeeks
                        || mScheduleType == ScheduleType.EveryNMonths;
                correct = !isPeriodic || ((mRepeatPeriod != null) && (mRepeatPeriod > 0));
            }
            if (!correct) {
                Toast.makeText(getApplication(), R.string.recurring_options_are_not_correct, Toast.LENGTH_LONG).show();
            }
            return correct;
        }

        //Checking splits
        BigDecimal splitsSum = BigDecimal.ZERO;
        for (Split split : mSplits) {
            splitsSum = splitsSum.add(split.getAmount());
        }
        if (hasSplits() && splitsSum.compareTo(mAmount) != 0) {
            Toast.makeText(getApplication(), R.string.split_sum_not_matches_transaction, Toast.LENGTH_LONG).show();
        }
        return !hasSplits() || splitsSum.compareTo(mAmount) == 0;

    }

    private int saveTransaction() {
        if (mMemo != null) {
            mMemo = mMemo.trim();
        }
        //updating balance
        if (mAccount != null) {
            mAccount.setBalance(mDatabase.getAccountDao().getBalance(mAccount.getId()));
        } else {
            return 0;
        }
        if (mOtherAccount != null) {
            mOtherAccount.setBalance(mDatabase.getAccountDao().getBalance(mOtherAccount.getId()));
        }
        if (mTransactionId > 0 && !mEditAndExecute) {
            Transaction oldTransaction = mDatabase.getTransactionDao().get(mTransactionId);
            if (oldTransaction.getAccountId() != mAccount.getId()) {
                //Changed transaction account
                Account oldAccount = mDatabase.getAccountDao().get(oldTransaction.getAccountId());
                if (oldAccount.getBalance() == null) {
                    oldAccount.setBalance(mDatabase.getAccountDao().getBalance(oldAccount.getId()));
                }
                oldAccount.setBalance(oldAccount.getBalance().subtract(oldTransaction.getAmount()));
                mDatabase.getAccountDao().update(oldAccount);
            } else {
                //The same account
                mAccount.setBalance(mAccount.getBalance().subtract(oldTransaction.getAmount()));
            }
            if (oldTransaction.getOtherTransactionId() != null) {
                //Edited transfer - need to update other account balance
                Transaction oldOtherTransaction = mDatabase.getTransactionDao().get(oldTransaction.getOtherTransactionId());
                if (oldOtherTransaction != null) {
                    Account oldOtherAccount = mDatabase.getAccountDao().get(oldOtherTransaction.getAccountId());
                    if (oldOtherAccount != null) {
                        BigDecimal oldOtherBalance = mDatabase.getAccountDao().getBalance(oldOtherAccount.getId());
                        oldOtherAccount.setBalance(oldOtherBalance.subtract(oldOtherTransaction.getAmount()));
                        mDatabase.getAccountDao().update(oldOtherAccount);
                    }
                    if (mOtherAccount == null) {
                        //removing transaction when changing transfer to transaction
                        oldOtherTransaction.setOtherTransactionId(null); //preventing removal of initial transaction
                        mDatabase.getTransactionDao().removeTransaction(oldOtherTransaction);
                        oldTransaction.setOtherTransactionId(null);
                        mDatabase.getTransactionDao().update(oldTransaction);
                    }
                }
            }
        }
        mAccount.setBalance(mAccount.getBalance().add(mAmount));
        mDatabase.getAccountDao().update(mAccount);

        Transaction otherTransaction = null;
        if (mOtherAccount != null) {
            otherTransaction = mTransactionId > 0 && !mEditAndExecute ?
                    mDatabase.getTransactionDao().getOther(mTransactionId) :
                    new Transaction();
            if (otherTransaction == null)
                otherTransaction = new Transaction();
//            otherTransaction.setReceiverId(null);
            otherTransaction.setReceiverId(mReceiver != null ? mReceiver.getId() : null);
            otherTransaction.setDate(mDate);
            otherTransaction.setAccountId(mOtherAccount.getId());
            if (mOtherAccount.getCurrencyId() != mCurrency.getId()) {
                mOtherAmount = mOtherAmount.abs().multiply(BigDecimal.valueOf(mAmount.negate().signum()));
                otherTransaction.setAmount(mOtherAmount);
            } else {
                otherTransaction.setAmount(mAmount.negate());
            }
            otherTransaction.setCategoryId(null);
            otherTransaction.setProjectId(mProject != null ? mProject.getId() : null);
            otherTransaction.setConfirmed(mConfirmed);
            otherTransaction.setMemo(mMemo);
            otherTransaction.setContact(mContact);

            mOtherAccount.setBalance(mOtherAccount.getBalance().add(otherTransaction.getAmount()));
            mDatabase.getAccountDao().update(mOtherAccount);
        }
        //Saving transaction
        Transaction transaction = mTransactionId > 0 && !mEditAndExecute
                ? mDatabase.getTransactionDao().get(mTransactionId)
                : new Transaction();
        transaction.setDate(mDate);
        transaction.setReceiverId(mReceiver != null ? mReceiver.getId() : null);
        transaction.setAmount(mAmount);
        transaction.setAccountId(mAccount.getId());
        transaction.setCategoryId(mCategory != null ? mCategory.getId() : null);
        transaction.setProjectId(mProject != null ? mProject.getId() : null);
        transaction.setConfirmed(mConfirmed);
        transaction.setNumber(mNumber);
        transaction.setMemo(mMemo);
        transaction.setContact(mContact);
        int transactionId;
        if (transaction.getId() > 0) {
            transactionId = mTransactionId;
            mDatabase.getTransactionDao().update(transaction);
        } else {
            transactionId = (int) mDatabase.getTransactionDao().add(transaction);
            transaction.setId(transactionId);
        }
        processTransactionTags(transaction.getId());
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.getId() > 0) {
                mDatabase.getTransactionDao().update(otherTransaction);
            } else {
                //Created new other transaction, making link
                otherTransaction.setOtherTransactionId(transactionId);
                int otherTransactionId = (int) mDatabase.getTransactionDao().add(otherTransaction);
                otherTransaction.setId(otherTransactionId);

                transaction.setOtherTransactionId(otherTransactionId);
                mDatabase.getTransactionDao().update(transaction);
            }
            processTransactionTags(otherTransaction.getId());
        } else if (mTransactionId > 0 && !mEditAndExecute) {
            transaction.setOtherTransactionId(null);
            mDatabase.getTransactionDao().update(transaction);
        }

        WidgetHelper.updateAllWidgets(getApplication());

        return transaction.getId();
    }

    private void processTransactionTags(int transactionId) {
        Set<String> tagsToSave = new HashSet<>(tags);
        List<String> currentTags = mDatabase.getTagDao().getTags(transactionId);
        //Removing tags
        for (String tag : currentTags) {
            if (!tagsToSave.contains(tag)) {
                mDatabase.getTagDao().removeTag(transactionId, tag);
                //Removing unused tags
//                if (mDatabase.getTagDao().isTagNotUsing(tag)) {
//                    mDatabase.getTagDao().removeTag(tag);
//                }
            }
        }
        //Adding new tags
        List<String> allTags = mDatabase.getTagDao().getAllTags();
        for (String tag : tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag))
                    mDatabase.getTagDao().insert(new Tag(tag));
                mDatabase.getTagDao().addTag(transactionId, tag);
            }
        }
    }

    private int saveScheduledTransaction() {
        ScheduledTransaction scheduledTransaction = mTransactionId > 0 && !mEditAndExecute
                ? mDatabase.getScheduledTransactionDao().get(mTransactionId)
                : new ScheduledTransaction();
        scheduledTransaction.setReceiverId(mReceiver != null ? mReceiver.getId() : null);
        scheduledTransaction.setDate(mDate);
        scheduledTransaction.setAccountId(mAccount.getId());
        scheduledTransaction.setAmount(mAmount);
        scheduledTransaction.setCategoryId(mCategory != null ? mCategory.getId() : null);
        scheduledTransaction.setProjectId(mProject != null ? mProject.getId() : null);
        scheduledTransaction.setConfirmed(mConfirmed);
        scheduledTransaction.setNumber(mNumber);
        scheduledTransaction.setMemo(mMemo);
        scheduledTransaction.setContact(mContact);
        if (mOtherAccount == null) {
            scheduledTransaction.setOtherTransactionId(null);
        }

        if (scheduledTransaction.getId() > 0) {
            ScheduledTransaction oldTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
            if (oldTransaction.getOtherTransactionId() != null) {
                //Edited transfer - need to update other account balance
                if (scheduledTransaction.getOtherTransactionId() == null) {
                    //removing transaction when changing transfer to transaction
                    ScheduledTransaction oldOtherTransaction = mDatabase.getScheduledTransactionDao().get(oldTransaction.getOtherTransactionId());
                    if (oldOtherTransaction != null) {
                        oldOtherTransaction.setOtherTransactionId(null); //preventing removal of initial transaction
                        mDatabase.getScheduledTransactionDao().remove(oldOtherTransaction);
                    }
                    oldTransaction.setOtherTransactionId(null);
                    mDatabase.getScheduledTransactionDao().update(oldTransaction);
                }
            }
        }

        ScheduledTransaction otherScheduledTransaction = null;
        if (mOtherAccount != null) {
            otherScheduledTransaction = mTransactionId > 0 && !mEditAndExecute
                    ? mDatabase.getScheduledTransactionDao().getOther(mTransactionId)
                    : new ScheduledTransaction();
            if (otherScheduledTransaction != null) {
                otherScheduledTransaction.setType(ScheduleType.None);
//            otherScheduledTransaction.setReceiverId(null);
                otherScheduledTransaction.setReceiverId(mReceiver != null ? mReceiver.getId() : null);
                otherScheduledTransaction.setDate(mDate);
                otherScheduledTransaction.setAccountId(mOtherAccount.getId());
                Account otherAccount = mDatabase.getAccountDao().get(mOtherAccount.getId());
                if (otherAccount != null) {
                    if (otherAccount.getCurrencyId() != mCurrency.getId()) {
                        mOtherAmount = mOtherAmount.abs().multiply(BigDecimal.valueOf(mAmount.negate().signum()));
                        otherScheduledTransaction.setAmount(mOtherAmount);
                    } else {
                        otherScheduledTransaction.setAmount(mAmount.negate());
                    }
                }
                otherScheduledTransaction.setCategoryId(null);
                otherScheduledTransaction.setProjectId(mProject != null ? mProject.getId() : null);
                otherScheduledTransaction.setConfirmed(mConfirmed);
                otherScheduledTransaction.setMemo(mMemo);
                otherScheduledTransaction.setContact(mContact);
            }
        }
        //Saving transaction
        if (scheduledTransaction.getId() > 0) {
            mDatabase.getScheduledTransactionDao().update(scheduledTransaction);
        } else {
            int transactionId = (int) mDatabase.getScheduledTransactionDao().add(scheduledTransaction);
            scheduledTransaction.setId(transactionId);
        }
        //Saving other transaction
        if (otherScheduledTransaction != null) {
            if (otherScheduledTransaction.getId() > 0) {
                mDatabase.getScheduledTransactionDao().update(otherScheduledTransaction);
            } else {
                //Created new other transaction, making link
                otherScheduledTransaction.setOtherTransactionId(scheduledTransaction.getId());
                int otherTransactionId = (int) mDatabase.getScheduledTransactionDao().add(otherScheduledTransaction);
                otherScheduledTransaction.setId(otherTransactionId);

                scheduledTransaction.setOtherTransactionId(otherTransactionId);
                mDatabase.getScheduledTransactionDao().update(scheduledTransaction);
            }
        }

        scheduledTransaction.setType(mScheduleType);
        scheduledTransaction.setRepeatPeriod(mRepeatPeriod);
        scheduledTransaction.setRepeatCount(mRepeatCount);
        scheduledTransaction.setNextPayDate(mNextPayDate);
        scheduledTransaction.setPayedCount(mPayedCount);
        scheduledTransaction.setBusinessDaysOnly(mBusinessDaysOnly);
        scheduledTransaction.setExecuteAutomatically(mExecuteAutomatically);
        scheduledTransaction.setGenerateNumber(mGenerateNumber);
        mDatabase.getScheduledTransactionDao().update(scheduledTransaction);

        if (scheduledTransaction.getOtherTransactionId() != null && otherScheduledTransaction != null) {
            otherScheduledTransaction.setType(ScheduleType.None);
            otherScheduledTransaction.setRepeatPeriod(scheduledTransaction.getRepeatPeriod());
            otherScheduledTransaction.setRepeatCount(scheduledTransaction.getRepeatCount());
            otherScheduledTransaction.setNextPayDate(scheduledTransaction.getNextPayDate());
            otherScheduledTransaction.setPayedCount(scheduledTransaction.getPayedCount());
            otherScheduledTransaction.setBusinessDaysOnly(scheduledTransaction.isBusinessDaysOnly());
            otherScheduledTransaction.setExecuteAutomatically(scheduledTransaction.isExecuteAutomatically());
            otherScheduledTransaction.setGenerateNumber(scheduledTransaction.isGenerateNumber());
            mDatabase.getScheduledTransactionDao().update(otherScheduledTransaction);
        }
        return scheduledTransaction.getId();
    }

    private void saveSplits(int transactionId) {
        TransactionDao dao = mDatabase.getTransactionDao();
        //adding splits
        for (int i = 0; i < mSplitsToAdd.size(); ++i) {
            mSplitsToAdd.get(i).setId(0);
            mSplitsToAdd.get(i).setTransactionId(transactionId);
            dao.add(mSplitsToAdd.get(i));
        }
        //editing splits
        for (int i = 0; i < mSplitsToEdit.size(); ++i) {
            dao.update(mSplitsToEdit.get(i));
        }
        //removing splits
        for (int i = 0; i < mSplitsToDelete.size(); ++i) {
            dao.remove(mSplitsToDelete.get(i));
        }
    }

    private void saveScheduledSplits(int transactionId) {
        ScheduledTransactionDao dao = mDatabase.getScheduledTransactionDao();
        //adding splits
        for (int i = 0; i < mSplitsToAdd.size(); ++i) {
            ScheduledSplit scheduledSplit = new ScheduledSplit();
            Split split = mSplitsToAdd.get(i);
            scheduledSplit.setAmount(split.getAmount());
            scheduledSplit.setCategoryId(split.getCategoryId());
            scheduledSplit.setProjectId(split.getProjectId());
            scheduledSplit.setMemo(split.getMemo());
            scheduledSplit.setTransactionId(transactionId);
            dao.add(scheduledSplit);
        }
        //editing splits
        for (int i = 0; i < mSplitsToEdit.size(); ++i) {
            Split split = mSplitsToEdit.get(i);
            ScheduledSplit scheduledSplit = dao.getSplit(split.getId());
            scheduledSplit.setAmount(split.getAmount());
            scheduledSplit.setCategoryId(split.getCategoryId());
            scheduledSplit.setProjectId(split.getProjectId());
            scheduledSplit.setMemo(split.getMemo());
            dao.update(scheduledSplit);
        }
        //removing splits
        for (int i = 0; i < mSplitsToDelete.size(); ++i) {
            dao.removeSplit(mSplitsToDelete.get(i).getId());
        }
    }

    private void saveImages(int transactionId) {
        for (TransactionImage image : images2Add) {
            image.setTransactionId(transactionId);
            mDatabase.getTransactionDao().add(image);
        }
        for (TransactionImage image : images2Delete) {
            mDatabase.getTransactionDao().remove(image);
        }
    }

    private void processSave() {
        Transaction oldTransaction = mTransactionId > 0 && !mIsDuplicate && !mEditAndExecute ?
                mDatabase.getTransactionDao().get(mTransactionId) :
                null;
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction);

        int transactionId;
        boolean flag = transactionLocationData.getValue() != null && transactionLocationData.getValue();
        boolean useLocation = (mEditAndExecute && flag) || (!mIsScheduledTransaction && (flag || (mEditModeData.getValue() != null && mEditModeData.getValue())));

        if (mCategory != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplication());
            if (preferences.getBoolean("auto_correct_amount", true)) {
                if (mCategory.isIncome()) {
                    setAmount(mAmount.abs());
                } else {
                    setAmount(mAmount.abs().negate());
                }
            }
        }

        if (!mIsScheduledTransaction || mEditAndExecute) {
            transactionId = saveTransaction();
            saveSplits(transactionId);
        } else {
            transactionId = saveScheduledTransaction();
            saveScheduledSplits(transactionId);
        }

        if (!mIsScheduledTransaction || mEditAndExecute) {
            Transaction transaction = mDatabase.getTransactionDao().get(transactionId);
            //updating location
            if (mTransactionLocation != null) {
                if (mTransactionLocation.getId() > 0) {
                    //updating existing location
                    mDatabase.getTransactionDao().update(mTransactionLocation);
                    if (transaction.getOtherTransactionId() != null) {
                        TransactionLocation location = mDatabase.getTransactionDao().getLocation(transaction.getId());
                        TransactionLocation otherLocation = mDatabase.getTransactionDao().getLocation(transaction.getOtherTransactionId());
                        if (otherLocation != null) {
                            location.setId(otherLocation.getId());
                            location.setTransactionId(otherLocation.getTransactionId());
                            mDatabase.getTransactionDao().update(location);
                        } else {
                            location.setId(0);
                            location.setTransactionId(transaction.getOtherTransactionId());
                            mDatabase.getTransactionDao().add(location);
                        }
                    }
                } else {
                    //there was no location before
                    mTransactionLocation.setTransactionId(transactionId);
                    mDatabase.getTransactionDao().add(mTransactionLocation);
                    if (transaction.getOtherTransactionId() != null) {
                        TransactionLocation otherLocation = mDatabase.getTransactionDao().getLocation(transactionId);
                        otherLocation.setId(0);
                        otherLocation.setTransactionId(transaction.getOtherTransactionId());
                        mDatabase.getTransactionDao().add(otherLocation);
                    }
                }
            } else if (useLocation && mLocation != null) {
                mTransactionLocation = new TransactionLocation();
                mTransactionLocation.setTransactionId(transactionId);
                mTransactionLocation.setLatitude(mLocation.getLatitude());
                mTransactionLocation.setLongitude(mLocation.getLongitude());
                mTransactionLocation.setAccuracy(mLocation.getAccuracy());
                if (mLocation.hasAltitude()) {
                    mTransactionLocation.setAltitude(mLocation.getAltitude());
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        if (mLocation.hasVerticalAccuracy()) {
                            mTransactionLocation.setAltitudeAccuracy((double) mLocation.getVerticalAccuracyMeters());
                        }
                    }
                }
                if (mLocation.getProvider().equals(LocationManager.GPS_PROVIDER)) {
                    mTransactionLocation.setLocationSource(LocationSourceEnum.Satellite);
                } else if (mLocation.getProvider().equals(LocationManager.NETWORK_PROVIDER)) {
                    mTransactionLocation.setLocationSource(LocationSourceEnum.Cellular);
                }
                mDatabase.getTransactionDao().add(mTransactionLocation);
                if (transaction.getOtherTransactionId() != null) {
                    mTransactionLocation.setTransactionId(transaction.getOtherTransactionId());
                    mDatabase.getTransactionDao().add(mTransactionLocation);
                }
            } else if (mTransactionId > 0 && mDatabase.getTransactionDao().getLocation(mTransactionId) != null) {
                mDatabase.getTransactionDao().removeLocation(mTransactionId);
            }

            //Updating images
            saveImages(transaction.getId());
            if (transaction.getOtherTransactionId() != null) {
                saveImages(transaction.getOtherTransactionId());
            }

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
        if (mIsScheduledTransaction) {
            int id = mEditAndExecute
                    ? mTransactionId
                    : transactionId;
            ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(id);
            if (scheduledTransaction == null)
                return;
            ScheduledTransaction otherScheduledTransaction = mDatabase.getScheduledTransactionDao().getOther(id);
            List<ScheduledSplit> scheduledSplits = new ArrayList<>();

            if (mEditAndExecute) {
                for (Split split : mDatabase.getTransactionDao().getSplits(transactionId)) {
                    ScheduledSplit scheduledSplit = new ScheduledSplit();
                    scheduledSplit.setAmount(split.getAmount());
                    scheduledSplit.setCategoryId(split.getCategoryId());
                    scheduledSplit.setProjectId(split.getProjectId());
                    scheduledSplit.setMemo(split.getMemo());
                    scheduledSplit.setTransactionId(mTransactionId);
                    scheduledSplits.add(scheduledSplit);
                }

                ScheduledTransactionHelper.skipScheduledTransaction(mDatabase, scheduledTransaction, otherScheduledTransaction);
            } else {
                scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(id);
            }

            //Updating history
            ScheduleEditHistory editMode = mEditAndExecute
                    ? ScheduleEditHistory.EditAndExecute
                    : mTransactionId > 0 ? ScheduleEditHistory.Edit : ScheduleEditHistory.Create;
            ScheduledTransactionHelper.updateScheduledHistory(mDatabase, scheduledTransaction, otherScheduledTransaction, scheduledSplits, editMode);
            if (ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction)) {
                ScheduledTransactionHelper.updateScheduledHistory(mDatabase, scheduledTransaction, otherScheduledTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
            }
        }
//        mHasChangedData.setValue(false);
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
            mReceiverTextData.postValue(getString(R.string.EmptyText));
        }
    }

    private void raiseCategory() {
        if (mCategory != null) {
            mCategoryTextData.postValue(mCategory.getFullName());
        } else if (mOtherAccount != null) {
            mCategoryTextData.postValue(String.format("[%s]", mOtherAccount.getName()));
        } else if (!mSplits.isEmpty()) {
            mCategoryTextData.postValue(getString(R.string.SplitText));
        } else {
            mCategoryTextData.postValue(getString(R.string.EmptyText));
        }
    }

    private void raiseProject() {
        if (mProject != null) {
            mProjectTextData.postValue(mProject.getFullName());
        } else if (!mSplits.isEmpty()) {
            mProjectTextData.postValue(getString(R.string.SplitText));
        } else {
            mProjectTextData.postValue(getString(R.string.EmptyText));
        }
    }

    private void raiseAmount() {
        if (mCurrency != null) {
            mAmountTextData.postValue(mCurrency.amountToText(mAmount));
        }
    }

    private void raiseAccount() {
        refreshCurrentCurrency();
        mAccountTextData.postValue(mAccount.getName());
        if (mAccount.getBalance() == null) {
            BigDecimal balance = mDatabase.getAccountDao().getBalance(mAccount.getId());
            mAccount.setBalance(balance);
            mDatabase.getAccountDao().update(mAccount);
        }
        if (mCurrency != null) {
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            mCurrency.setPreserveDecimals(preserveDecimals);
            mAccountBalanceTextData.postValue(mCurrency.amountToText(mAccount.getBalance()));
        }
        raiseAmount();
    }

    private void refreshCurrentCurrency() {
        if (mAccount != null)
            mCurrency = mDatabase.getCurrencyDao().getForAccount(mAccount.getId());
        if (mCurrency == null) {
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
        }
    }

    private void raiseMemo() {
        mMemoData.postValue(
                mMemo != null
                        ? removeLineBreaks(mMemo)
                        : null
        );
    }

    private String removeLineBreaks(String string) {
        return string != null
                ? string.replace("\r", "\r\n").replace("\r\n\n", "\r\n")
                : null;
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

    private void raiseImages() {
        mImagesData.postValue(images);
    }

    private void raiseTags() {
        tagsData.postValue(tags);
    }

    public void generateNextNumber() {
        setNumber(getNextNumber(mAccount != null ? mAccount.getId() : 0));
    }

    private String getNextNumber(int accountId) {

        String numberText = mDatabase.getTransactionDao().getLatestNumber(accountId);
        if (numberText != null && !StringUtils.isEmpty(numberText)) {
            try {
                int number = Integer.parseInt(numberText) + 1;
                return String.valueOf(number);
            } catch (NumberFormatException ignored) {
            }
        }
        return numberText;
    }

    private void fillDataFromReceiver(Receiver receiver) {
        if (PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
                && mReceiver == null && mTransactionId == 0 && !mIsScheduledTransaction) {
            Transaction transaction = mDatabase.getTransactionDao().getLatestTransactionForReceiver(receiver.getId());
            if (transaction != null) {
                AutoFillingFieldsHelper helper = new AutoFillingFieldsHelper(PreferenceManager.getDefaultSharedPreferences(getApplication()).getString(PreferencesHelper.AUTO_FILLING_FIELDS, null));
                //Account
                if (!mAccountChanged && (helper.allFields() || helper.account())) {
                    Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
                    if (mAccount.getId() != account.getId()) {
                        setNumber("");
                    }
                    setAccount(account);
                    raiseAccount();
                }
                //Amount
                if ((mAmount.compareTo(BigDecimal.ZERO) == 0) && (helper.allFields() || helper.amount())) {
                    setAmount(transaction.getAmount());
                }

                boolean interrupt = mCategory != null || mOtherAccount != null || mProject != null || !StringUtils.isEmpty(mContact) || !StringUtils.isEmpty(mMemo);
                if (!interrupt) {
                    if (!hasSplits()) {
                        //Category
                        if (helper.allFields() || helper.category()) {
                            if (transaction.getCategoryId() != null && mCategory == null) {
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
                            } else if (transaction.getOtherTransactionId() != null && mOtherAccount == null) {
                                Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
                                Account account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                                setOtherAccount(account);
                            }
                        }
                        //Project
                        if (mProject == null && transaction.getProjectId() != null && (helper.allFields() || helper.project())) {
                            Project project = mDatabase.getProjectDao().get(transaction.getProjectId());
                            setProject(project);
                        }
                        //Splits
                        if (helper.allFields() || helper.splits()) {
                            List<Split> splits = mDatabase.getTransactionDao().getSplits(transaction.getId());
                            if (!splits.isEmpty()) {
                                resetSplits();
                                for (Split split : splits) {
                                    split.setId(0);
                                }
                                addSplits(splits);
                            }
                        }
                    }
                    //Memo
                    if (transaction.getMemo() != null && !StringUtils.isEmpty(transaction.getMemo()) && (helper.allFields() || helper.memo())) {
                        setMemo(transaction.getMemo());
                    }
                    //Contact
                    if (transaction.getContact() != null && !StringUtils.isEmpty(transaction.getContact()) && (helper.allFields() || helper.contact())) {
                        setContact(transaction.getContact());
                    }
                    //Images
//                    List<TransactionImage> localImages = readImages(transaction.getId());
//                    for (TransactionImage image : localImages) {
//                        image.setId(0);
//                        image.setTransactionId(0);
//                        images2Add.add(image);
//                    }
//                    images.addAll(localImages);
//                    raiseImages();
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

    //Scheduled transaction methods

    private ScheduleType mScheduleType;
    private Integer mRepeatPeriod;
    private Integer mRepeatCount;
    private Date mNextPayDate;
    private int mPayedCount;
    private boolean mBusinessDaysOnly;
    private boolean mExecuteAutomatically;
    private boolean mGenerateNumber;

    private MutableLiveData<ScheduleType> mScheduleTypeData = new MutableLiveData<>();
    private MutableLiveData<String> mRepeatCountData = new MutableLiveData<>();
    private MutableLiveData<String> mRepeatPeriodData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mBusinessDaysOnlyData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mExecuteAutomaticallyData = new MutableLiveData<>();
    private MutableLiveData<Boolean> mGenerateNumberData = new MutableLiveData<>();

    public LiveData<ScheduleType> scheduleType() {
        return mScheduleTypeData;
    }

    public LiveData<String> repeatCount() {
        return mRepeatCountData;
    }

    public LiveData<String> repeatPeriod() {
        return mRepeatPeriodData;
    }

    public LiveData<Boolean> businessDaysOnly() {
        return mBusinessDaysOnlyData;
    }

    public LiveData<Boolean> executeAutomatically() {
        return mExecuteAutomaticallyData;
    }

    public LiveData<Boolean> generateNumber() {
        return mGenerateNumberData;
    }

    public Integer getRepeatPeriod() {
        return mRepeatPeriod;
    }

    public void setScheduleType(ScheduleType type) {
        if (mScheduleType != type) {
            mScheduleType = type;
            mRepeatPeriod = null;
            mRepeatCount = null;
            updateNextPayDate();
            raiseScheduleType();
            raiseRepeatPeriod();
            raiseRepeatCount();
            raiseChanged();
        }
    }

    public void setRepeatCount(Integer count) {
        if (IntegerUtils.valueChanged(mRepeatCount, count)) {
            mRepeatCount = count;
            raiseRepeatCount();
            raiseChanged();
        }
    }

    public void setRepeatPeriod(Integer count) {
        if (IntegerUtils.valueChanged(mRepeatPeriod, count)) {
            mRepeatPeriod = count;
            updateNextPayDate();
            raiseRepeatPeriod();
            raiseChanged();
        }
    }

    public void setBusinessDaysOnly(boolean flag) {
        if (mBusinessDaysOnly != flag) {
            mBusinessDaysOnly = flag;
            updateNextPayDate();
            raiseBusinessDaysOnly();
            raiseChanged();
        }
    }

    public void setExecuteAutomatically(boolean flag) {
        if (mExecuteAutomatically != flag) {
            mExecuteAutomatically = flag;
            raiseExecuteAutomatically();
            raiseChanged();
        }
    }

    public void setGenerateNumber(boolean flag) {
        if (mGenerateNumber != flag) {
            mGenerateNumber = flag;
            raiseGenerateNumber();
            raiseChanged();
        }
    }

    private void raiseScheduleType() {
        mScheduleTypeData.postValue(mScheduleType);
    }

    private void raiseRepeatCount() {
        mRepeatCountData.postValue(mRepeatCount != null ? Integer.toString(mRepeatCount) : "");
    }

    private void raiseRepeatPeriod() {
        mRepeatPeriodData.postValue(mRepeatPeriod != null ? Integer.toString(mRepeatPeriod) : "");
    }

    private void raiseBusinessDaysOnly() {
        mBusinessDaysOnlyData.postValue(mBusinessDaysOnly);
    }

    private void raiseExecuteAutomatically() {
        mExecuteAutomaticallyData.postValue(mExecuteAutomatically);
    }

    private void raiseGenerateNumber() {
        mGenerateNumberData.postValue(mGenerateNumber);
    }

    private void updateNextPayDate() {
        mNextPayDate = ScheduledTransactionFactory.getNextPayDate(
                mScheduleType,
                mDate,
                mDate,
                mPayedCount,
                mRepeatPeriod,
                mBusinessDaysOnly
        );
    }

    private String getString(int resourceId) {
        Activity activity = ((App) getApplication()).getActivity();
        return activity != null ? activity.getString(resourceId) : "";
    }

    private List<TransactionImage> readImages(int transactionId) {
        List<TransactionImage> images = new ArrayList<>();
        Cursor cursor = mDatabase.query("SELECT TransactionImageID, Note, length(Image) FROM TransactionImage WHERE ParentTransactionTransactionID=?", new Object[]{transactionId});
        while (cursor.moveToNext()) {
            TransactionImage image = new TransactionImage();
            image.setId(cursor.getInt(0));
            image.setTransactionId(transactionId);
            image.setNote(cursor.getString(1));
            int size = cursor.getInt(2);
            image.setImage(readImage(image.getId(), size));
            images.add(image);
        }
        return images;
    }

    private byte[] readImage(int imageId, int size) {
        //Reading with 1Mb buffer
        byte[] image = new byte[size];
        int start = 0;
        while (start < size) {
            int length = Math.min(1024 * 1024, size - start);
            Cursor cursor = mDatabase.query("SELECT substr(Image,?,?) FROM TransactionImage WHERE TransactionImageID=?", new Object[]{start + 1, length, imageId});
            cursor.moveToNext();
            byte[] blob = cursor.getBlob(0);
            System.arraycopy(blob, 0, image, start, blob.length);
            start += length;
        }
        return image;
    }
}
