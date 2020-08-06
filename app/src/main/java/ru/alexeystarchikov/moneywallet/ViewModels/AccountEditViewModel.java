package ru.alexeystarchikov.moneywallet.ViewModels;

import android.content.Context;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.preference.PreferenceManager;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountEditViewModel extends ViewModel {
    private MoneyWalletDatabase database;
    private EventBus eventBus;

    private int accountId;
    private Currency currency;
    private String name;
    private AccountType type;
    private BigDecimal initialBalance;
    private boolean opened;
    private boolean considered;
    private String description;
    private String additionalInfo;
    private byte[] image;
    private boolean preserveDecimals;

    private MutableLiveData<Boolean> editModeData = new MutableLiveData<>();
    private MutableLiveData<String> nameData = new MutableLiveData<>();
    private MutableLiveData<Currency> currencyData = new MutableLiveData<>();
    private MutableLiveData<String> initialBalanceTextData = new MutableLiveData<>();
    private MutableLiveData<AccountType> typeData = new MutableLiveData<>();
    private MutableLiveData<Boolean> openedData = new MutableLiveData<>();
    private MutableLiveData<Boolean> consideredData = new MutableLiveData<>();
    private MutableLiveData<String> descriptionData = new MutableLiveData<>();
    private MutableLiveData<String> additionalInfoData = new MutableLiveData<>();
    private MutableLiveData<byte[]> imageData = new MutableLiveData<>();

    @Inject
    AccountEditViewModel(MoneyWalletDatabase database, EventBus eventBus) {
        this.database = database;
        this.eventBus = eventBus;
    }

    public void init(Context context, int accountId) {
        this.accountId = accountId;
        initialBalance = BigDecimal.ZERO;
        if (accountId > 0) {
            Account account = database.getAccountDao().get(accountId);
            currency = database.getCurrencyDao().getForAccount(accountId);
            name = account.getName();
            type = account.getType();
            opened = account.isOpen();
            considered = account.isConsiderBalance();
            description = account.getDescription();
            additionalInfo = account.getAdditionalInfo();
            image = account.getImage();
        } else {
            currency = database.getCurrencyDao().getMainCurrency();
            if (currency == null) {
                List<Currency> currencies = database.getCurrencyDao().getAll();
                if (!currencies.isEmpty()) {
                    currency = currencies.get(0);
                }
            }
            if (currency == null) {
                //No currencies, creating new one
                database.getCurrencyDao().add(new Currency("US Dollar", "$", 2, "USD", true, true));
                currency = database.getCurrencyDao().getMainCurrency();
            }
            name = "";
            type = AccountType.Cash;
            opened = true;
            considered = true;
            description = null;
            additionalInfo = null;
            image = null;
        }
        preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        currency.setPreserveDecimals(preserveDecimals);

        editModeData.postValue(accountId > 0);
        nameData.postValue(name);
        currencyData.postValue(currency);
        typeData.postValue(type);
        initialBalanceTextData.postValue(currency.amountToText(initialBalance));
        openedData.postValue(opened);
        consideredData.postValue(considered);
        descriptionData.postValue(description);
        additionalInfoData.postValue(additionalInfo);
        imageData.postValue(image);
    }

    public LiveData<Boolean> editMode() {
        return editModeData;
    }

    public LiveData<String> name() {
        return nameData;
    }

    public LiveData<AccountType> type() {
        return typeData;
    }

    public LiveData<String> initialBalanceText() {
        return initialBalanceTextData;
    }

    public LiveData<Boolean> opened() {
        return openedData;
    }

    public LiveData<Boolean> considered() {
        return consideredData;
    }

    public LiveData<String> description() {
        return descriptionData;
    }

    public LiveData<String> additionalInfo() {
        return additionalInfoData;
    }

    public LiveData<byte[]> image() {
        return imageData;
    }

    public LiveData<Currency> currency() {
        return currencyData;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public Currency getCurrency() {
        return currency;
    }

    public byte[] getImage() {
        return image;
    }

    public AccountType getType() {
        return type;
    }

    public void setName(String value) {
        if (StringUtils.textChanged(name, value)) {
            name = value;
            nameData.postValue(value);
        }
    }

    public void setType(AccountType value) {
        if (type != value) {
            type = value;
            typeData.postValue(value);
            if (!StringUtils.isEmpty(additionalInfo)) {
                additionalInfo = null;
                additionalInfoData.postValue(null);
            }
        }
    }

    public void setInitialBalance(BigDecimal value) {
        if (initialBalance.compareTo(value) != 0) {
            initialBalance = value;
            initialBalanceTextData.postValue(currency.amountToText(value));
        }
    }

    public void setOpened(boolean value) {
        if (opened != value) {
            opened = value;
            openedData.postValue(value);
        }
    }

    public void setConsidered(boolean value) {
        if (considered != value) {
            considered = value;
            consideredData.postValue(value);
        }
    }

    public void setDescription(String value) {
        if (StringUtils.textChanged(description, value)) {
            description = value;
            descriptionData.postValue(value);
        }
    }

    public <T> T getAdditionalValue(String name, T defaultValue) {
        return AccountHelper.getValue(additionalInfo, name, defaultValue);
    }

    public <T> void setAdditionalValue(String name, T value) {
        String info = AccountHelper.setValue(additionalInfo, name, value);
        if (StringUtils.textChanged(info, additionalInfo)) {
            additionalInfo = info;
            additionalInfoData.postValue(info);
        }
    }

    public void setImage(byte[] value) {
        if (image != value) {
            image = value;
            imageData.postValue(value);
        }
    }

    public void setCurrency(Currency value) {
        if (!currency.equals(value)) {
            currency = value;
            currency.setPreserveDecimals(preserveDecimals);
            currencyData.postValue(currency);
            initialBalanceTextData.postValue(currency.amountToText(initialBalance));
            additionalInfoData.postValue(additionalInfo);
        }
    }

    public void save(Context context) {
        Account account = accountId > 0
                ? database.getAccountDao().get(accountId)
                : new Account();
        account.setName(name);
        account.setType(type);
        account.setOpen(opened);
        account.setConsiderBalance(considered);
        account.setDescription(description);
        account.setAdditionalInfo(additionalInfo);
        account.setCurrencyId(currency.getId());
        account.setImage(image);
        if (accountId > 0) {
            boolean needResetReview = database.getAccountDao().get(accountId).isConsiderBalance() != account.isConsiderBalance();
            database.getAccountDao().update(account);
            if (needResetReview)
                PreferencesHelper.resetReview(context);
        } else {
            account.setId((int) database.getAccountDao().add(account));
            if (initialBalance.compareTo(BigDecimal.ZERO) != 0) {
                Transaction transaction = new Transaction();
                transaction.setAmount(initialBalance);
                transaction.setAccountId(account.getId());
                transaction.setConfirmed(true);
                transaction.setMemo(context.getString(R.string.account_edit_initial_balance_transaction_memo));
                transaction.setId((int) database.getTransactionDao().add(transaction));

                TransactionNotification newTransactionNotification = ModelFactory.toNotification(database, transaction);
                eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(null, newTransactionNotification));
            }
        }
    }
}
