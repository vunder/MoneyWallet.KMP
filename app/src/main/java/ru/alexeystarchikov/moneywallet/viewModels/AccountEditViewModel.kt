package ru.alexeystarchikov.moneywallet.viewModels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

@HiltViewModel
class AccountEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private var accountId = emptyGuid()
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
    private val currencyFlow = MutableStateFlow<Currency?>(null)
    private val initialBalanceTextData = MutableLiveData<String>()
    private val typeData = MutableLiveData<AccountType>()
    private val openedData = MutableLiveData<Boolean>()
    private val consideredData = MutableLiveData<Boolean>()
    private val descriptionData = MutableLiveData<String?>()
    private val additionalInfoData = MutableLiveData<String?>()
    private val imageData = MutableLiveData<ByteArray?>()

    suspend fun init(context: Context, accountId: UUID, accountType: AccountType) {
        this.accountId = accountId
        initialBalance = BigDecimal.ZERO
        if (accountId.isNotEmpty()) {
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
            currency = database.currencyRepo.mainCurrency(viewModelScope).first()
            if (currency == null) {
                throw Exception("No currency")
//                val currencies = database.currencyDao.all
//                if (currencies.isNotEmpty()) {
//                    currency = currencies[0]
//                }
            }
            if (currency == null) {
                //No currencies, creating new one
                database.currencyDao.add(
                    Currency(
                        "US Dollar",
                        "$",
                        2,
                        "USD",
                        prefix = true,
                        main = true
                    )
                )
                currency = database.currencyRepo.mainCurrency(viewModelScope).first()
            }
            name = ""
            type = accountType
            opened = true
            considered = true
            description = null
            additionalInfo = null
            image = null
        }
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        currency!!.setPreserveDecimals(preserveDecimals)
        editModeData.postValue(accountId.isNotEmpty())
        nameData.postValue(name)
        currencyFlow.emit(currency)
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

    fun additionalInfoFlow(): Flow<String?> = additionalInfoData.asFlow()

    fun image(): LiveData<ByteArray?> {
        return imageData
    }

    fun allCurrencies(): Flow<List<Currency>> = database.currencyRepo.observeAll(viewModelScope)

    fun currency() = currencyFlow.asStateFlow()

    fun getInitialBalance(): BigDecimal? {
        return initialBalance
    }

    fun setName(value: String) {
        if (name != value) {
            name = value
            nameData.postValue(value)
        }
    }

    fun setType(value: AccountType) {
        if (type != value) {
            type = value
            typeData.postValue(value)
            if (!additionalInfo.isNullOrBlank()) {
                additionalInfo = null
                additionalInfoData.postValue(additionalInfo)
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
        if (description != value) {
            description = value
            descriptionData.postValue(value)
        }
    }

    fun setAdditionalInfo(value: String?) {
        if (additionalInfo != value) {
            additionalInfo = value
            additionalInfoData.postValue(value)
        }
    }

    fun <T> getAdditionalValue(name: String?, defaultValue: T): T {
        return AccountHelper.getValue(additionalInfo, name, defaultValue)
    }

    fun <T> setAdditionalValue(name: String?, value: T) {
        val info = AccountHelper.setValue(additionalInfo, name, value)
        if (info != additionalInfo) {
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
            viewModelScope.launch {
                currencyFlow.emit(currency!!)
            }
            initialBalanceTextData.postValue(currency!!.amountToText(initialBalance))
            additionalInfoData.postValue(additionalInfo)
        }
    }

    fun save(context: Context) {
        val account = if (accountId.isNotEmpty()) database.accountDao[accountId] else Account()
        account!!.name = name!!
        account.type = type!!
        account.isOpen = opened
        account.isConsiderBalance = considered
        account.description = description
        account.additionalInfo = additionalInfo
        account.currencyId = currency!!.id
        account.image = image
        if (accountId.isNotEmpty()) {
            val needResetDashboard =
                database.accountDao[accountId]!!.isConsiderBalance != account.isConsiderBalance
            database.accountDao.update(account)
            if (needResetDashboard) PreferencesHelper.resetDashboard(context)
        } else {
            database.accountDao.add(account)
            if (initialBalance!!.compareTo(BigDecimal.ZERO) != 0) {
                val transaction = Transaction()
                transaction.amount = initialBalance!!
                transaction.accountId = account.id
                transaction.isConfirmed = true
                transaction.memo =
                    context.getString(R.string.account_edit_initial_balance_transaction_memo)
                database.transactionDao.add(transaction)
                val newTransactionNotification = toNotification(database, transaction)
                GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
            }
        }
        GlobalBus.post(DataChangeNotification("Account", account))
    }
}
