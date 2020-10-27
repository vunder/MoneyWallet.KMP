package ru.alexeystarchikov.moneywallet.ViewModels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.Services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import javax.inject.Inject

class AccountEditViewModel @Inject internal constructor(private val database: MoneyWalletDatabase, private val eventBus: EventBus) : ViewModel() {
    private var accountId = 0
    var currency: Currency? = null
        private set
    var name: String? = null
        private set
    var type: AccountType? = null
        private set
    private var initialBalance: BigDecimal? = null
    private var opened = false
    private var considered = false
    private var description: String? = null
    private var additionalInfo: String? = null
    var image: ByteArray? = null
        private set
    private var preserveDecimals = false
    private val editModeData = MutableLiveData<Boolean>()
    private val nameData = MutableLiveData<String>()
    private val currencyData = MutableLiveData<Currency?>()
    private val initialBalanceTextData = MutableLiveData<String>()
    private val typeData = MutableLiveData<AccountType>()
    private val openedData = MutableLiveData<Boolean>()
    private val consideredData = MutableLiveData<Boolean>()
    private val descriptionData = MutableLiveData<String?>()
    private val additionalInfoData = MutableLiveData<String?>()
    private val imageData = MutableLiveData<ByteArray?>()

    fun init(context: Context?, accountId: Int) {
        this.accountId = accountId
        initialBalance = BigDecimal.ZERO
        if (accountId > 0) {
            val account = database.accountDao[accountId]
            currency = database.currencyDao.getForAccount(accountId)
            name = account!!.name
            type = account.type
            opened = account.isOpen
            considered = account.isConsiderBalance
            description = account.description
            additionalInfo = account.additionalInfo
            image = account.image
        } else {
            currency = database.currencyDao.mainCurrency
            if (currency == null) {
                val currencies = database.currencyDao.all
                if (currencies.isNotEmpty()) {
                    currency = currencies[0]
                }
            }
            if (currency == null) {
                //No currencies, creating new one
                database.currencyDao.add(Currency("US Dollar", "$", 2, "USD", prefix = true, main = true))
                currency = database.currencyDao.mainCurrency
            }
            name = ""
            type = AccountType.Cash
            opened = true
            considered = true
            description = null
            additionalInfo = null
            image = null
        }
        preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        currency!!.setPreserveDecimals(preserveDecimals)
        editModeData.postValue(accountId > 0)
        nameData.postValue(name)
        currencyData.postValue(currency)
        typeData.postValue(type)
        initialBalanceTextData.postValue(currency!!.amountToText(initialBalance))
        openedData.postValue(opened)
        consideredData.postValue(considered)
        descriptionData.postValue(description)
        additionalInfoData.postValue(additionalInfo)
        imageData.postValue(image)
    }

    fun editMode(): LiveData<Boolean> {
        return editModeData
    }

    fun name(): LiveData<String> {
        return nameData
    }

    fun type(): LiveData<AccountType> {
        return typeData
    }

    fun initialBalanceText(): LiveData<String> {
        return initialBalanceTextData
    }

    fun opened(): LiveData<Boolean> {
        return openedData
    }

    fun considered(): LiveData<Boolean> {
        return consideredData
    }

    fun description(): LiveData<String?> {
        return descriptionData
    }

    fun additionalInfo(): LiveData<String?> {
        return additionalInfoData
    }

    fun image(): LiveData<ByteArray?> {
        return imageData
    }

    fun currency(): LiveData<Currency?> {
        return currencyData
    }

    fun getInitialBalance(): BigDecimal? {
        return initialBalance
    }

    fun setName(value: String) {
        if (textChanged(name, value)) {
            name = value
            nameData.postValue(value)
        }
    }

    fun setType(value: AccountType) {
        if (type != value) {
            type = value
            typeData.postValue(value)
            if (!isEmpty(additionalInfo)) {
                additionalInfo = null
                additionalInfoData.postValue(null)
            }
        }
    }

    fun setInitialBalance(value: BigDecimal?) {
        if (initialBalance!!.compareTo(value) != 0) {
            initialBalance = value
            initialBalanceTextData.postValue(currency!!.amountToText(value))
        }
    }

    fun setOpened(value: Boolean) {
        if (opened != value) {
            opened = value
            openedData.postValue(value)
        }
    }

    fun setConsidered(value: Boolean) {
        if (considered != value) {
            considered = value
            consideredData.postValue(value)
        }
    }

    fun setDescription(value: String?) {
        if (textChanged(description, value)) {
            description = value
            descriptionData.postValue(value)
        }
    }

    fun <T> getAdditionalValue(name: String?, defaultValue: T): T {
        return AccountHelper.getValue(additionalInfo, name, defaultValue)
    }

    fun <T> setAdditionalValue(name: String?, value: T) {
        val info = AccountHelper.setValue(additionalInfo, name, value)
        if (textChanged(info, additionalInfo)) {
            additionalInfo = info
            additionalInfoData.postValue(info)
        }
    }

    fun setImage(value: ByteArray?) {
        if (image != value) {
            image = value
            imageData.postValue(value)
        }
    }

    fun setCurrency(value: Currency) {
        if (currency != value) {
            currency = value
            currency!!.setPreserveDecimals(preserveDecimals)
            currencyData.postValue(currency)
            initialBalanceTextData.postValue(currency!!.amountToText(initialBalance))
            additionalInfoData.postValue(additionalInfo)
        }
    }

    fun save(context: Context) {
        val account = if (accountId > 0) database.accountDao[accountId] else Account()
        account!!.name = name!!
        account.type = type!!
        account.isOpen = opened
        account.isConsiderBalance = considered
        account.description = description
        account.additionalInfo = additionalInfo
        account.currencyId = currency!!.id
        account.image = image
        if (accountId > 0) {
            val needResetReview = database.accountDao[accountId]!!.isConsiderBalance != account.isConsiderBalance
            database.accountDao.update(account)
            if (needResetReview) PreferencesHelper.resetReview(context)
        } else {
            account.id = database.accountDao.add(account).toInt()
            if (initialBalance!!.compareTo(BigDecimal.ZERO) != 0) {
                val transaction = Transaction()
                transaction.amount = initialBalance!!
                transaction.accountId = account.id
                transaction.isConfirmed = true
                transaction.memo = context.getString(R.string.account_edit_initial_balance_transaction_memo)
                transaction.id = database.transactionDao.add(transaction).toInt()
                val newTransactionNotification = toNotification(database, transaction)
                eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(null, newTransactionNotification))
            }
        }
    }
}
