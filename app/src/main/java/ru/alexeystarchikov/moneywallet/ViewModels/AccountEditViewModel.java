package ru.alexeystarchikov.moneywallet.ViewModels;

import android.content.Context;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.preference.PreferenceManager;

import com.google.gson.internal.$Gson$Preconditions;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountEditViewModel extends ViewModel {
    private MoneyWalletDatabase database;

    private int accountId;
    private int currencyId;
    private Currency currency;
    private String name;
    private AccountType type;
    private BigDecimal initialBalance;
    private boolean opened;
    private boolean considered;
    private String description;
    private String additionalInfo;
    private boolean preserveDecimals;

    private MutableLiveData<Boolean> editModeData = new MutableLiveData<>();
    private MutableLiveData<String> nameData = new MutableLiveData<>();
    private MutableLiveData<String> initialBalanceTextData = new MutableLiveData<>();
    private MutableLiveData<AccountType> typeData = new MutableLiveData<>();
    private MutableLiveData<Boolean> openedData = new MutableLiveData<>();
    private MutableLiveData<Boolean> consideredData = new MutableLiveData<>();
    private MutableLiveData<String> descriptionData = new MutableLiveData<>();
    private MutableLiveData<String> additionalInfoData = new MutableLiveData<>();

    @Inject
    public AccountEditViewModel(MoneyWalletDatabase database) {
        this.database = database;
    }

    public void init(Context context, int accountId) {
        this.accountId = accountId;
        initialBalance = BigDecimal.ZERO;
        if (accountId > 0) {
            Account account = database.getAccountDao().get(accountId);
            currencyId = account.getCurrencyId();
            currency = database.getCurrencyDao().getForAccount(accountId);
            name = account.getName();
            type = account.getType();
            opened = account.isOpen();
            considered = account.isConsiderBalance();
            description = account.getDescription();
            additionalInfo = account.getAdditioanlInfo();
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
            currencyId = currency.getId();
            name = "";
            type = AccountType.Cash;
            opened = true;
            considered = true;
            description = null;
            additionalInfo = null;
        }
        preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        currency.setPreserveDecimals(preserveDecimals);

        editModeData.postValue(accountId > 0);
        nameData.postValue(name);
        typeData.postValue(type);
        initialBalanceTextData.postValue(currency.amountToText(initialBalance));
        openedData.postValue(opened);
        consideredData.postValue(considered);
        descriptionData.postValue(description);
        additionalInfoData.postValue(additionalInfo);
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

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public Currency getCurrency() {
        return currency;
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

    public void save(Context context) {
        Account account = accountId > 0
                ? database.getAccountDao().get(accountId)
                : new Account();
        account.setName(name);
        account.setType(type);
        account.setOpen(opened);
        account.setConsiderBalance(considered);
        account.setDescription(description);
        account.setAdditioanlInfo(additionalInfo);
        account.setCurrencyId(currencyId);
        if (accountId > 0) {
            database.getAccountDao().update(account);
        } else {
            account.setId((int) database.getAccountDao().add(account));
            if (initialBalance.compareTo(BigDecimal.ZERO) != 0) {
                Transaction transaction = new Transaction();
                transaction.setAmount(initialBalance);
                transaction.setAccountId(account.getId());
                transaction.setConfirmed(true);
                transaction.setMemo(context.getString(R.string.account_edit_initial_balance_transaction_memo));
                transaction.setId((int) database.getTransactionDao().add(transaction));
            }
        }
        PreferencesHelper.resetReview(context);
    }
}
