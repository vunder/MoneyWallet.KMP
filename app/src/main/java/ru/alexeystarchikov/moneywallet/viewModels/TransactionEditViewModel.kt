package ru.alexeystarchikov.moneywallet.viewModels

import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.NoAccountsException
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_ACCOUNT_ID
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_AMOUNT
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_DATE
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_RECEIPT_INFO
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.CurrencyTransferDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper.processTemplates
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

@HiltViewModel
class TransactionEditViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {

    sealed class CategoryData {
        data class Category(val value: ru.alexeystarchikov.moneywallet.models.Category) :
            CategoryData()

        data class Transfer(val account: Account) : CategoryData()

        data class Splits(val splits: Boolean = true) : CategoryData()
    }

    sealed class ProjectData {
        data class Project(val value: ru.alexeystarchikov.moneywallet.models.Project) :
            ProjectData()

        data class Splits(val splits: Boolean = true) : ProjectData()
    }

    private val _editModeFlow = MutableStateFlow(false)
    private val mAccountFlow = MutableStateFlow<Account?>(null)
    private val mReceiverFlow = MutableStateFlow<Receiver?>(null)
    private val mCategoryDataFlow = MutableStateFlow<CategoryData?>(null)
    private val mProjectDataFlow = MutableStateFlow<ProjectData?>(null)
    private val mAmountFlow = MutableStateFlow<BigDecimal>(BigDecimal.ZERO)
    private val _memoFlow = MutableStateFlow<String?>(null)
    private val _numberFlow = MutableStateFlow<String?>(null)
    private val _contactFlow = MutableStateFlow<String?>(null)

    //Should start GPS tracking
    private val _canTrackLocationFlow = MutableStateFlow(false)

    //Transaction location switch state
    private val _transactionLocationFlow = MutableStateFlow(false)

    //Does transaction have location data or not
    private val _hasLocationFlow = MutableStateFlow(false)

    //Able to change location manually
    private val _canChangeLocationFlow = MutableStateFlow(false)
    private val _changeLocationExistingTransactionFlow = MutableStateFlow(false)
    private val _dateFlow = MutableStateFlow<Date>(Calendar.getInstance(Locale.getDefault()).time)
    private val _isConfirmedFlow = MutableStateFlow(false)
    private val _hasChangedFlow = MutableStateFlow(false)
    private val _splitsFlow = MutableSharedFlow<List<Split>>(1)
    private val _imagesFlow = MutableSharedFlow<List<TransactionImage>>(1)
    private val _tagsFlow = MutableSharedFlow<List<String>>(1)
    private val _splitsSumFlow = MutableStateFlow(BigDecimal.ZERO)
    private val _splitsExtraFlow = MutableStateFlow(BigDecimal.ZERO)
    private val _splitsExceededFlow = MutableStateFlow(false)
    private val _splitsHasExtraFlow = MutableStateFlow(false)
    private val _splitsSplitAmountFlow = MutableStateFlow(false)
    var isEditMode = false
        private set
    private var mTransactionId: UUID = emptyGuid()
    private var mDate: Date = Date()
    private var mAmount = BigDecimal.ZERO
    private var mOtherAmount: BigDecimal? = null
    private var mAccount: Account? = null
    private var mCurrency: Currency? = null
    private var mOtherAccount: Account? = null
    private var mReceiver: Receiver? = null
    private var mCategory: Category? = null
    private var mProject: Project? = null
    private var mMemo: String? = null
    private var mNumber: String? = null
    private var mContact: String? = null
    private var mConfirmed = false
    private var mAccountChanged = false
    private var mTransactionLocation: TransactionLocation? = null
    private var mLocation: Location? = null
    private var shouldRemoveLocation = false
    private var mIsScheduledTransaction = false
    private var mEditAndExecute = false
    private var mIsDuplicate = false
    private var mSplits: MutableList<Split> = ArrayList()
    private val mSplitsToAdd: MutableList<Split> = ArrayList()
    private val mSplitsToEdit: MutableList<Split> = ArrayList()
    private val mSplitsToDelete: MutableList<Split> = ArrayList()
    private var images: MutableList<TransactionImage> = ArrayList()
    private val images2Add: MutableList<TransactionImage> = ArrayList()
    private val images2Delete: MutableList<TransactionImage> = ArrayList()
    private var tagsList: MutableList<String> = ArrayList()
    private var mAutoGenerateNumber = false

    val accountFlow = mAccountFlow.filterNotNull()
    val currencyFlow = accountFlow.flatMapLatest {
        mDatabase.currencyDao.getForAccountFlow(it.id)
    }.onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }
    val receiverFlow = mReceiverFlow.asStateFlow()
    val categoryFlow = mCategoryDataFlow.asStateFlow()
    val projectFlow = mProjectDataFlow.asStateFlow()
    val amountFlow = mAmountFlow.asStateFlow()

    fun init(
        transactionId: UUID,
        isDuplicate: Boolean,
        schedule: Boolean,
        isScheduledTransaction: Boolean,
        editAndExecute: Boolean,
        arguments: Bundle,
        autoGenerateNumber: Boolean,
        context: Context
    ) {
        mLocation = null
        shouldRemoveLocation = false
        _hasChangedFlow.update { false }
        mAccountChanged = false
        mTransactionId = transactionId
        mIsScheduledTransaction = isScheduledTransaction
        mIsDuplicate = isDuplicate
        mEditAndExecute = editAndExecute
        isEditMode = transactionId.isNotEmpty() && !isDuplicate && !editAndExecute && !schedule
        _editModeFlow.update { isEditMode }
        mSplitsToAdd.clear()
        mSplitsToEdit.clear()
        mSplitsToDelete.clear()
        images2Add.clear()
        images2Delete.clear()
        images.clear()
        tagsList.clear()
        mSplits.clear()

        mAutoGenerateNumber = autoGenerateNumber

        val transaction: Transaction?
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        if (mTransactionId.isNotEmpty()) {
            if (!isScheduledTransaction) {
                if (!isDuplicate) {
                    mTransactionLocation = mDatabase.transactionDao.getLocation(mTransactionId)
                }
                transaction = mDatabase.transactionDao[mTransactionId] ?: run {
                    Log.w("transaction", "null transaction")
                    Transaction()
                }
                mSplits.addAll(mDatabase.transactionDao.getSplits(mTransactionId))
                if (transaction.otherTransactionId != null) {
                    val otherTransaction =
                        mDatabase.transactionDao[transaction.otherTransactionId!!]
                    mOtherAccount = if (otherTransaction != null) {
                        mDatabase.accountDao[otherTransaction.accountId]
                    } else {
                        mDatabase.accountDao.all()[0]
                    }
                }
                images.addAll(readImages(mTransactionId))
                tagsList.addAll(mDatabase.tagDao.getTags(mTransactionId))
            } else {
                transaction = Transaction()
                if (!editAndExecute) {
                    transaction.id = mTransactionId
                }
                mDatabase.scheduledTransactionDao[mTransactionId]?.let { scheduledTransaction ->
                    transaction.receiverId = scheduledTransaction.receiverId
                    transaction.date =
                        if (editAndExecute) Calendar.getInstance(Locale.getDefault()).time else scheduledTransaction.date
                    transaction.accountId = scheduledTransaction.accountId
                    transaction.amount = scheduledTransaction.amount
                    transaction.categoryId = scheduledTransaction.categoryId
                    transaction.projectId = scheduledTransaction.projectId
                    transaction.isConfirmed = scheduledTransaction.isConfirmed
                    if (scheduledTransaction.isGenerateNumber) {
                        transaction.number = getNextNumber(transaction.accountId)
                    }
                    transaction.memo = if (editAndExecute) processTemplates(
                        context,
                        scheduledTransaction.memo,
                        transaction.date
                    ) else scheduledTransaction.memo
                    transaction.contact = scheduledTransaction.contact
                    transaction.otherTransactionId = scheduledTransaction.otherTransactionId
                    if (scheduledTransaction.otherTransactionId != null) {
                        mOtherAccount =
                            mDatabase.accountDao[mDatabase.scheduledTransactionDao[scheduledTransaction.otherTransactionId!!]!!.accountId]
                    }
                    //Splits
                    val scheduledSplits =
                        mDatabase.scheduledTransactionDao.getSplits(mTransactionId)
                    for ((id, amount1, projectId, categoryId, memo, transactionId1) in scheduledSplits) {
                        val split = Split()
                        if (!editAndExecute) {
                            split.id = id
                            split.transactionId = transactionId1
                        }
                        split.amount = amount1
                        split.categoryId = categoryId
                        split.projectId = projectId
                        split.memo = if (editAndExecute) processTemplates(
                            context,
                            memo,
                            scheduledTransaction.nextPayDate
                        ) else memo
                        mSplits.add(split)
                        if (editAndExecute) {
                            mSplitsToAdd.add(split)
                        }
                    }
                    //Recurring options
                    mScheduleType = scheduledTransaction.type
                    mRepeatPeriod = scheduledTransaction.repeatPeriod
                    mRepeatCount = scheduledTransaction.repeatCount
                    mNextPayDate = scheduledTransaction.nextPayDate
                    mPayedCount = scheduledTransaction.payedCount
                    mBusinessDaysOnly = scheduledTransaction.isBusinessDaysOnly
                    mExecuteAutomatically = scheduledTransaction.isExecuteAutomatically
                    mGenerateNumber = scheduledTransaction.isGenerateNumber
                }
            }
            if (isDuplicate || schedule) {
                transaction.date = Calendar.getInstance(Locale.getDefault()).time
                transaction.number = null
                transaction.id = emptyGuid()
                transaction.isConfirmed = false
                mTransactionId = emptyGuid()
                for (split in mSplits) {
                    mSplitsToAdd.add(
                        split.copy(id = emptyGuid(), transactionId = emptyGuid())
                    )
                }
                mSplits.clear()
                mSplits.addAll(mSplitsToAdd)
                for (image in images) {
                    images2Add.add(
                        image.copy(id = emptyGuid(), transactionId = emptyGuid())
                    )
                }
                images.clear()
                images.addAll(images2Add)
                if (mIsScheduledTransaction || schedule) {
                    mPayedCount = 0
                }
            }
        } else {
            transaction = Transaction()
            mOtherAccount = null
            val accountId: UUID = if (arguments.containsKey(ARG_ACCOUNT_ID)) {
                arguments.getUUID(ARG_ACCOUNT_ID)
            } else {
                val id = preferenceAccessor.lastUsedAccountId
                if (id.isNotEmpty() && mDatabase.accountDao[id] == null) {
                    preferenceAccessor.resetLastUsedAccount()
                    emptyGuid()
                } else
                    id
            }
            if (accountId.isNotEmpty()) {
                transaction.accountId = mDatabase.accountDao[accountId]!!.id
            } else {
                val accounts = mDatabase.accountDao.all()
                if (accounts.isNotEmpty()) {
                    transaction.accountId = accounts[0].id
                } else {
                    throw NoAccountsException()
                }
            }
            transaction.amount = BigDecimal.ZERO
            transaction.date = Calendar.getInstance(Locale.getDefault()).time
            if (arguments.containsKey(ARG_DATE)) {
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    arguments.getSerializable(ARG_DATE, Date::class.java)
                else
                    arguments.getSerializable(ARG_DATE) as? Date
                        )?.let { transaction.date = it }
            }
            if (arguments.containsKey(ARG_AMOUNT)) {
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    arguments.getSerializable(ARG_AMOUNT, BigDecimal::class.java)
                else
                    arguments.getSerializable(ARG_AMOUNT) as? BigDecimal
                        )?.let { transaction.amount = it }
            }
            if (arguments.containsKey(ARG_RECEIPT_INFO)) {
                raiseChanged()
            }
            if (mIsScheduledTransaction) {
                mScheduleType = ScheduleType.Once
                mNextPayDate = mDate
            }
        }
        if (isScheduledTransaction) {
            transaction.id = emptyGuid()
        }
        mDate = transaction.date
        mAccount = mDatabase.accountDao[transaction.accountId] ?: mDatabase.accountDao.first()
        mReceiver =
            if (transaction.receiverId != null) mDatabase.receiverDao[transaction.receiverId] else null
        mCategory =
            if (transaction.categoryId != null) mDatabase.categoryDao[transaction.categoryId] else null
        mProject =
            if (transaction.projectId != null) mDatabase.projectDao[transaction.projectId] else null
        mMemo = transaction.memo
        mNumber = transaction.number
        mConfirmed = transaction.isConfirmed
        mContact = transaction.contact
        mAmount = transaction.amount
        if (transaction.otherTransactionId != null)
            mOtherAmount = mDatabase.transactionDao[transaction.otherTransactionId!!]?.amount
        if (mAutoGenerateNumber && (mTransactionId.isEmpty() || mEditAndExecute)) {
            mNumber = getNextNumber(mAccount?.id ?: emptyGuid())
        }
        raiseDate()
        viewModelScope.launch {
            raiseAccount()
        }
        raiseReceiver()
        raiseCategory()
        raiseProject()
        raiseMemo()
        raiseNumber()
        raiseConfirmed()
        raiseContact()
        raiseSplits()
        raiseImages()
        raiseTags()
        if (schedule) {
            mIsScheduledTransaction = true
            mScheduleType = ScheduleType.Once
            mNextPayDate = mDate
        }
        if (mIsScheduledTransaction) {
            raiseScheduleType()
            raiseRepeatCount()
            raiseRepeatPeriod()
            raiseBusinessDaysOnly()
            raiseExecuteAutomatically()
            raiseGenerateNumber()
            if (mTransactionId.isEmpty())
                updateNextPayDate()
        }
        val useLocationByDefault =
            preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true)
        _canTrackLocationFlow.update { useLocationByDefault && !isEditMode && !isScheduledMode }
        _transactionLocationFlow.update { useLocationByDefault }
        val hasLocation = mTransactionLocation?.id?.isNotEmpty() == true
        _hasLocationFlow.update { isEditMode && hasLocation }
        _canChangeLocationFlow.update { !isScheduledMode && (!isEditMode && useLocationByDefault || isEditMode && hasLocation) }
        _changeLocationExistingTransactionFlow.update { !isScheduledMode && isEditMode && !hasLocation }
    }

    fun initFromTransaction(transaction: Transaction, tags: List<String>?) {
        mConfirmed = transaction.isConfirmed
        raiseConfirmed()
        mCategory = mDatabase.categoryDao[transaction.categoryId]
        mOtherAccount = null
        raiseCategory()
        mReceiver = mDatabase.receiverDao[transaction.receiverId]
        raiseReceiver()
        mProject = mDatabase.projectDao[transaction.projectId]
        raiseProject()
        mMemo = transaction.memo.removeLineBreaks()
        raiseMemo()
        mAmount = transaction.amount
        raiseAmount()
        mAccount = mDatabase.accountDao[transaction.accountId] ?: mDatabase.accountDao.first()
        viewModelScope.launch {
            raiseAccount()
        }
        mContact = transaction.contact
        raiseContact()
        this.tagsList.addAll(tags ?: ArrayList())
        raiseTags()
        mSplits.clear()
    }

    fun asTransaction(): Transaction =
        Transaction().apply {
            id = mTransactionId
            accountId = mAccount!!.id
            amount = mAmount!!
            categoryId = mCategory?.id
            projectId = mProject?.id
            receiverId = mReceiver?.id
            memo = mMemo
            isConfirmed = mConfirmed
            contact = mContact
        }

    var account: Account?
        get() = mAccount
        set(account) {
            if (account != null && mAccount?.id != account.id) {
                mAccountChanged = true
                mAccount = account
                if (mAutoGenerateNumber && (mTransactionId.isEmpty() || mEditAndExecute)) {
                    mNumber = getNextNumber(mAccount?.id ?: emptyGuid())
                    raiseNumber()
                } else {
                    setNumber("")
                }
                viewModelScope.launch {
                    raiseAccount()
                }
                raiseSplitsSum()
                raiseChanged()
            }
        }

    var otherAccount: Account?
        get() = mOtherAccount
        set(otherAccount) {
            if (mOtherAccount?.id != otherAccount?.id) {
                mCategory = null
                mOtherAccount = otherAccount
                raiseCategory()
                raiseChanged()
            }
        }

    fun editMode() = _editModeFlow.asStateFlow()
    fun date() = _dateFlow.asStateFlow()

    fun hasSplits(): Boolean = mSplits.isNotEmpty()

    fun contact() = _contactFlow.asStateFlow()
    fun canTrackLocation() = _canTrackLocationFlow.asStateFlow()
    fun hasChanged() = _hasChangedFlow.asStateFlow()
    fun transactionLocation() = _transactionLocationFlow.asStateFlow()
    fun hasLocation() = _hasLocationFlow.asStateFlow()
    fun canChangeLocation() = _canChangeLocationFlow.asStateFlow()
    fun changeLocationExistingTransaction() = _changeLocationExistingTransactionFlow.asStateFlow()

    fun memo() = _memoFlow.asStateFlow()
    fun number() = _numberFlow.asStateFlow()
    fun confirmed() = _isConfirmedFlow.asStateFlow()
    fun splitsSum() = _splitsSumFlow.asStateFlow()
    fun splitsExtra() = _splitsExtraFlow.asStateFlow()
    fun splitsHasExtra() = _splitsHasExtraFlow.asStateFlow()
    fun splitsSplitAmount() = _splitsSplitAmountFlow.asStateFlow()
    fun splitsExceeded() = _splitsExceededFlow.asStateFlow()
    fun splits() = _splitsFlow.asSharedFlow()
    fun images() = _imagesFlow.asSharedFlow()
    fun tags() = _tagsFlow.asSharedFlow()

    val category: Category?
        get() = mCategory

    fun setCategory(value: Category?, context: Context) {
        resetSplits()
        if (mCategory?.id != value?.id) {
            mOtherAccount = null
            mCategory = value
            raiseCategory()
            raiseChanged()
            if (value != null) {
                val preferences =
                    PreferenceManager.getDefaultSharedPreferences(context)
                if (preferences.getBoolean("auto_correct_amount", true)) {
                    amount = if (value.isIncome) {
                        mAmount!!.abs()
                    } else {
                        mAmount!!.abs().negate()
                    }
                }
            }
        }
    }

    var project: Project?
        get() = mProject
        set(project) {
            resetSplits()
            if (mProject?.id != project?.id) {
                mProject = project
                raiseProject()
                raiseChanged()
            }
        }
    var amount: BigDecimal
        get() = if (mAmount != null) mAmount!! else BigDecimal.ZERO
        set(amount) {
            if (mAmount != null && mAmount!!.compareTo(amount) != 0) {
                mAmount = amount
                raiseAmount()
                raiseSplitsSum()
                raiseChanged()
            }
        }
    val receiver: Receiver?
        get() = mReceiver

    fun setReceiver(value: Receiver?, context: Context) {
        if (mReceiver?.id != value?.id) {
            fillDataFromReceiver(value, context)
            mReceiver = value
            raiseReceiver()
            raiseChanged()
        }
    }

    var date: Date
        get() = mDate
        set(date) {
            if (mDate.compareTo(date) == 0) return
            mDate = date
            updateNextPayDate()
            raiseDate()
            raiseChanged()
        }

    var tags: List<String>
        get() = tagsList
        set(value) {
            if (tagsList.toTypedArray().contentEquals(value.distinct().toTypedArray())) return
            tagsList.clear()
            tagsList.addAll(value)
            raiseTags()
            raiseChanged()
        }

    val isScheduledMode: Boolean
        get() = mIsScheduledTransaction && !mEditAndExecute

    private fun setOtherAmount(amount: BigDecimal) {
        if (mOtherAmount == null || mOtherAmount!!.compareTo(amount) != 0) {
            mOtherAmount = amount
            raiseChanged()
        }
    }

    fun clearCategory() {
        resetSplits()
        if (mCategory == null && mOtherAccount == null) return
        mCategory = null
        mOtherAccount = null
        raiseCategory()
        raiseChanged()
    }

    fun setNumber(numberText: String?) {
        if ((mNumber ?: "") != (numberText ?: "")) {
            mAutoGenerateNumber = false
            mNumber = numberText
            raiseNumber()
            raiseChanged()
        }
    }

    fun clearReceiver() {
        if (mReceiver == null) return
        mReceiver = null
        raiseReceiver()
        raiseChanged()
    }

    fun clearProject() {
        resetSplits()
        if (mProject == null) return
        mProject = null
        raiseProject()
        raiseChanged()
    }

    fun resetSplits() {
        if (mSplits.isEmpty()) return
        mSplitsToAdd.clear()
        mSplitsToEdit.clear()
        for (split in mSplits) {
            if (split.id.isNotEmpty()) {
                mSplitsToDelete.add(split)
            }
        }
        mSplits.clear()
        mProject = null
        mCategory = null
        raiseCategory()
        raiseProject()
        raiseSplits()
        raiseChanged()
    }

    fun setContact(contact: String?) {
        if ((mContact ?: "") != (contact ?: "")) {
            mContact = contact
            raiseContact()
            raiseChanged()
        }
    }

    fun setTransactionLocation(useLocation: Boolean) {
        val prevValue = _transactionLocationFlow.value
        if (prevValue != useLocation) {
            _transactionLocationFlow.update { useLocation }
            _canTrackLocationFlow.update { !isEditMode && useLocation }
            if (!isEditMode) {
                _canChangeLocationFlow.update { useLocation }
            }
            _changeLocationExistingTransactionFlow.update { false }
        }
    }

    fun setMemo(memo: String?) {
        if ((mMemo ?: "") != (memo ?: "")) {
            mMemo = memo
            raiseMemo()
            raiseChanged()
        }
    }

    fun setConfirmed(state: Boolean) {
        if (mConfirmed != state) {
            mConfirmed = state
            raiseConfirmed()
            raiseChanged()
        }
    }

    fun setManualLocation(latitude: Double, longitude: Double) {
        if (mTransactionLocation == null) {
            mTransactionLocation = TransactionLocation()
        }
        shouldRemoveLocation = false
        mTransactionLocation!!.latitude = latitude
        mTransactionLocation!!.longitude = longitude
        mTransactionLocation!!.locationSource = LocationSourceEnum.Manual
        _hasLocationFlow.update { true }
        _canChangeLocationFlow.update { true }
        _changeLocationExistingTransactionFlow.update { false }
        raiseChanged()
    }

    fun hasNoFixedLocation(): Boolean {
        return mTransactionLocation == null
    }

    var location: Location?
        get() {
            if (mTransactionLocation != null) {
                val location = Location("")
                location.latitude = mTransactionLocation!!.latitude
                location.longitude = mTransactionLocation!!.longitude
                if (mTransactionLocation!!.altitude != null) {
                    location.altitude = mTransactionLocation!!.altitude!!
                }
                return location
            }
            return mLocation
        }
        set(location) {
            if (mLocation == null && location != null)
                _canChangeLocationFlow.tryEmit(_canChangeLocationFlow.value)
            mLocation = location
        }

    fun removeLocation() {
        shouldRemoveLocation = true
        mTransactionLocation = null
        _hasLocationFlow.update { false }
        _canChangeLocationFlow.update { false }
        _changeLocationExistingTransactionFlow.update { !isScheduledMode }
        raiseChanged()
    }

    val newSplitAmount: BigDecimal?
        get() {
            if (mSplits.isEmpty()) return BigDecimal.ZERO
            var amount = mAmount
            for ((_, amount1) in mSplits) {
                amount = amount!!.subtract(amount1)
            }
            return amount
        }

    fun addSplit(split: Split) {
        mCategory = null
        mProject = null
        mSplits.add(split)
        mSplitsToAdd.add(split)
        raiseSplits()
        raiseCategory()
        raiseProject()
        raiseChanged()
    }

    fun addSplits(splits: List<Split>?) {
        mCategory = null
        mProject = null
        mSplits.addAll(splits!!)
        mSplitsToAdd.addAll(splits)
        raiseSplits()
        raiseCategory()
        raiseProject()
        raiseChanged()
    }

    fun editSplit(sourceSplit: Split, updatedSplit: Split) {
        if (sourceSplit != updatedSplit) {
            sourceSplit.categoryId = updatedSplit.categoryId
            sourceSplit.projectId = updatedSplit.projectId
            sourceSplit.amount = updatedSplit.amount
            sourceSplit.memo = updatedSplit.memo
            if (sourceSplit.id.isNotEmpty()) {
                var found = false
                for (i in mSplitsToEdit.indices) {
                    if (sourceSplit.id == mSplitsToEdit[i].id) {
                        found = true
                        break
                    }
                }
                if (!found) {
                    mSplitsToEdit.add(sourceSplit)
                }
            }
            raiseSplits()
            raiseChanged()
        }
    }

    fun deleteSplit(split: Split) {
        if (split.id.isEmpty()) {
            //Deleting added split
            for (i in mSplitsToAdd.indices) {
                val (_, _, projectId, categoryId, memo) = mSplitsToAdd[i]
                if (categoryId == split.categoryId &&
                    projectId == split.projectId &&
                    mSplitsToAdd[i].amount.compareTo(split.amount) == 0 &&
                    memo == split.memo
                ) {
                    mSplitsToAdd.removeAt(i)
                    break
                }
            }
        } else {
            //Deleting existing split. Trying to find it in "edit-list"
            for (i in mSplitsToEdit.indices) {
                if (mSplitsToEdit[i].id == split.id) {
                    mSplitsToEdit.removeAt(i)
                    break
                }
            }
            mSplitsToDelete.add(split)
        }
        mSplits.remove(split)
        raiseSplits()
        raiseCategory()
        raiseProject()
        raiseChanged()
    }

    fun addImage(bytes: ByteArray?) {
        Log.d("", "Adding new image")
        val image = TransactionImage()
        image.image = bytes
        images.add(image)
        images2Add.add(image)
        raiseImages()
        raiseChanged()
    }

    fun deleteImages(images: List<TransactionImage>) {
        for (image in images) {
            this.images.remove(image)
            images2Add.remove(image)
            if (image.id.isNotEmpty()) {
                images2Delete.add(image)
            }
        }
        raiseImages()
        raiseChanged()
    }

    fun save(activity: FragmentActivity) = flow {
        //checking canSave
        if (!canSave(activity)) {
            emit(false)
            return@flow
        }

        //Checking for currency transfer
        if (mOtherAccount != null) {
            val otherCurrency = mDatabase.currencyDao[mOtherAccount!!.currencyId]
            if (mCurrency?.id != otherCurrency?.id) {
                val newAmount = CurrencyTransferDialogFragment.transfer(
                    activity.supportFragmentManager,
                    mAmount,
                    mCurrency!!.id,
                    otherCurrency!!.id,
                    mOtherAmount
                )
                    .firstOrNull()
                if (newAmount != null) {
                    setOtherAmount(newAmount)
                    if (newAmount != BigDecimal.ZERO) {
                        processSave(activity)
                        emit(true)
                    } else {
                        emit(false)
                    }
                } else {
                    emit(false)
                }
                return@flow
            }
        }
        processSave(activity)
        emit(true)
    }

    private fun canSave(context: Context): Boolean {
        if (mAmount!!.compareTo(BigDecimal.ZERO) == 0) return false

        //Checking scheduled parameters
        if (mIsScheduledTransaction && !mEditAndExecute) {
            var correct = false
            if (mScheduleType === ScheduleType.EveryDaysOfWeek) {
                if (mRepeatPeriod != null) {
                    for (i in 0..6) {
                        val shift = 1 shl i
                        if (mRepeatPeriod!! and shift != 0) {
                            correct = true
                            break
                        }
                    }
                }
            } else {
                val isPeriodic =
                    mScheduleType === ScheduleType.EveryNDays || mScheduleType === ScheduleType.EveryNWeeks || mScheduleType === ScheduleType.EveryNMonths
                correct = !isPeriodic || mRepeatPeriod != null && mRepeatPeriod!! > 0
            }
            if (!correct) {
                Toast.makeText(
                    context,
                    R.string.recurring_options_are_not_correct,
                    Toast.LENGTH_LONG
                ).show()
            }
            return correct
        }

        //Checking splits
        var splitsSum = BigDecimal.ZERO
        for ((_, amount1) in mSplits) {
            splitsSum = splitsSum.add(amount1)
        }
        if (hasSplits() && splitsSum.compareTo(mAmount) != 0) {
            Toast.makeText(
                context,
                R.string.split_sum_not_matches_transaction,
                Toast.LENGTH_LONG
            ).show()
        }
        return !hasSplits() || splitsSum.compareTo(mAmount) == 0
    }

    private fun saveTransaction(context: Context): UUID {
        if (mMemo != null) {
            mMemo = mMemo!!.trim { it <= ' ' }
        }
        //updating balance
        if (mAccount != null) {
            mAccount!!.balance = mDatabase.accountDao.getBalance(mAccount!!.id)
        } else {
            return emptyGuid()
        }
        if (mOtherAccount != null) {
            mOtherAccount!!.balance = mDatabase.accountDao.getBalance(mOtherAccount!!.id)
        }
        if (mTransactionId.isNotEmpty() && !mEditAndExecute) {
            val oldTransaction = mDatabase.transactionDao[mTransactionId]
            if (oldTransaction!!.accountId != mAccount!!.id) {
                //Changed transaction account
                val oldAccount = mDatabase.accountDao[oldTransaction.accountId]
                if (oldAccount!!.balance == null) {
                    oldAccount.balance = mDatabase.accountDao.getBalance(oldAccount.id)
                }
                oldAccount.balance = oldAccount.balance!!.subtract(oldTransaction.amount)
                mDatabase.accountDao.update(oldAccount)
            } else {
                //The same account
                mAccount!!.balance = mAccount!!.balance!!.subtract(oldTransaction.amount)
            }
            if (oldTransaction.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                val oldOtherTransaction =
                    mDatabase.transactionDao[oldTransaction.otherTransactionId!!]
                if (oldOtherTransaction != null) {
                    if (oldOtherTransaction.accountId != mOtherAccount?.id) {
                        mDatabase.accountDao[oldOtherTransaction.accountId]?.let {
                            it.balance = mDatabase.accountDao.getBalance(it.id)
                                .subtract(oldOtherTransaction.amount)
                            mDatabase.accountDao.update(it)
                        }
                    } else {
                        mOtherAccount?.balance =
                            mOtherAccount?.balance?.subtract(oldOtherTransaction.amount)
                    }
                    if (mOtherAccount == null) {
                        //removing transaction when changing transfer to transaction
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction
                        mDatabase.transactionDao.removeTransaction(oldOtherTransaction)
                        oldTransaction.otherTransactionId = null
                        mDatabase.transactionDao.update(oldTransaction)
                    }
                }
            }
        }
        mAccount!!.balance = mAccount!!.balance!!.add(mAmount)
        mDatabase.accountDao.update(mAccount!!)
        var otherTransaction: Transaction? = null
        if (mOtherAccount != null) {
            otherTransaction =
                if (mTransactionId.isNotEmpty() && !mEditAndExecute)
                    mDatabase.transactionDao.getOther(mTransactionId) ?: Transaction()
                else
                    Transaction()
            //            otherTransaction.setReceiverId(null);
            otherTransaction.receiverId = if (mReceiver != null) mReceiver!!.id else null
            otherTransaction.date = mDate
            otherTransaction.accountId = mOtherAccount!!.id
            if (mOtherAccount!!.currencyId != mCurrency!!.id) {
                mOtherAmount = (mOtherAmount ?: mAmount).abs()
                    .multiply(BigDecimal.valueOf(mAmount!!.negate().signum().toLong()))
                otherTransaction.amount = mOtherAmount!!
            } else {
                otherTransaction.amount = mAmount!!.negate()
            }
            otherTransaction.categoryId = null
            otherTransaction.projectId = if (mProject != null) mProject!!.id else null
            otherTransaction.isConfirmed = mConfirmed
            otherTransaction.memo = mMemo
            otherTransaction.contact = mContact
            mOtherAccount!!.balance = mOtherAccount!!.balance!!.add(otherTransaction.amount)
            mDatabase.accountDao.update(mOtherAccount!!)
        }
        //Saving transaction
        val transaction =
            if (mTransactionId.isNotEmpty() && !mEditAndExecute)
                mDatabase.transactionDao[mTransactionId]
            else
                Transaction()

        transaction!!.apply {
            date = mDate
            receiverId = if (mReceiver != null) mReceiver!!.id else null
            amount = mAmount!!
            accountId = mAccount!!.id
            categoryId = if (mCategory != null) mCategory!!.id else null
            projectId = if (mProject != null) mProject!!.id else null
            isConfirmed = mConfirmed
            number = mNumber
            memo = mMemo
            contact = mContact
        }
        if (transaction.id.isNotEmpty()) {
            mDatabase.transactionDao.update(transaction)
        } else {
            mDatabase.transactionDao.add(transaction)
        }
        processTransactionTags(transaction.id)
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.id.isNotEmpty()) {
                mDatabase.transactionDao.update(otherTransaction)
            } else {
                //Created new other transaction, making link
                otherTransaction.otherTransactionId = transaction.id
                mDatabase.transactionDao.add(otherTransaction)
                transaction.otherTransactionId = otherTransaction.id
                mDatabase.transactionDao.update(transaction)
            }
            processTransactionTags(otherTransaction.id)
        } else if (mTransactionId.isNotEmpty() && !mEditAndExecute) {
            transaction.otherTransactionId = null
            mDatabase.transactionDao.update(transaction)
        }
        updateAllWidgets(context)
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
        if (otherTransaction != null) {
            GlobalBus.post(DataChangeNotification("Transaction", otherTransaction))
        }
        return transaction.id
    }

    private fun processTransactionTags(transactionId: UUID) {
        val tagsToSave: Set<String> = HashSet(tagsList)
        val currentTags = mDatabase.tagDao.getTags(transactionId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                mDatabase.tagDao.removeTag(transactionId, tag)
                //Removing unused tags
//                if (mDatabase.getTagDao().isTagNotUsing(tag)) {
//                    mDatabase.getTagDao().removeTag(tag);
//                }
            }
        }
        //Adding new tags
        val allTags = mDatabase.tagDao.allTags
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) mDatabase.tagDao.add(Tag(tag))
                mDatabase.tagDao.addTag(transactionId, tag)
            }
        }
    }

    private fun saveScheduledTransaction(): UUID {
        val scheduledTransaction =
            if (mTransactionId.isNotEmpty() && !mEditAndExecute) mDatabase.scheduledTransactionDao[mTransactionId] else ScheduledTransaction()
        scheduledTransaction!!.receiverId = if (mReceiver != null) mReceiver!!.id else null
        scheduledTransaction.date = mDate
        scheduledTransaction.accountId = mAccount!!.id
        scheduledTransaction.amount = mAmount!!
        scheduledTransaction.categoryId = if (mCategory != null) mCategory!!.id else null
        scheduledTransaction.projectId = if (mProject != null) mProject!!.id else null
        scheduledTransaction.isConfirmed = mConfirmed
        scheduledTransaction.number = mNumber
        scheduledTransaction.memo = mMemo
        scheduledTransaction.contact = mContact
        if (mOtherAccount == null) {
            scheduledTransaction.otherTransactionId = null
        }
        if (scheduledTransaction.id.isNotEmpty()) {
            val oldTransaction = mDatabase.scheduledTransactionDao[mTransactionId]
            if (oldTransaction!!.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                if (scheduledTransaction.otherTransactionId == null) {
                    //removing transaction when changing transfer to transaction
                    val oldOtherTransaction =
                        mDatabase.scheduledTransactionDao[oldTransaction.otherTransactionId!!]
                    if (oldOtherTransaction != null) {
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction
                        mDatabase.scheduledTransactionDao.remove(oldOtherTransaction)
                    }
                    oldTransaction.otherTransactionId = null
                    mDatabase.scheduledTransactionDao.update(oldTransaction)
                }
            }
        }
        var otherScheduledTransaction: ScheduledTransaction? = null
        if (mOtherAccount != null) {
            otherScheduledTransaction =
                if (mTransactionId.isNotEmpty() && !mEditAndExecute)
                    mDatabase.scheduledTransactionDao.getOther(mTransactionId)
                        ?: ScheduledTransaction()
                else
                    ScheduledTransaction()
            otherScheduledTransaction.type = ScheduleType.None
            //            otherScheduledTransaction.setReceiverId(null);
            otherScheduledTransaction.receiverId =
                if (mReceiver != null) mReceiver!!.id else null
            otherScheduledTransaction.date = mDate
            otherScheduledTransaction.accountId = mOtherAccount!!.id
            val otherAccount = mDatabase.accountDao[mOtherAccount!!.id]
            if (otherAccount != null) {
                if (otherAccount.currencyId != mCurrency!!.id) {
                    mOtherAmount = (mOtherAmount ?: mAmount).abs()
                        .multiply(BigDecimal.valueOf(mAmount!!.negate().signum().toLong()))
                    otherScheduledTransaction.amount = mOtherAmount!!
                } else {
                    otherScheduledTransaction.amount = mAmount!!.negate()
                }
            }
            otherScheduledTransaction.categoryId = null
            otherScheduledTransaction.projectId = if (mProject != null) mProject!!.id else null
            otherScheduledTransaction.isConfirmed = mConfirmed
            otherScheduledTransaction.memo = mMemo
            otherScheduledTransaction.contact = mContact
        }
        //Saving transaction
        if (scheduledTransaction.id.isNotEmpty()) {
            mDatabase.scheduledTransactionDao.update(scheduledTransaction)
        } else {
            mDatabase.scheduledTransactionDao.add(scheduledTransaction)
        }
        //Saving other transaction
        if (otherScheduledTransaction != null) {
            if (otherScheduledTransaction.id.isNotEmpty()) {
                mDatabase.scheduledTransactionDao.update(otherScheduledTransaction)
            } else {
                // Created new other transaction, making link
                otherScheduledTransaction.otherTransactionId = scheduledTransaction.id
                mDatabase.scheduledTransactionDao.add(otherScheduledTransaction)
                scheduledTransaction.otherTransactionId = otherScheduledTransaction.id
                mDatabase.scheduledTransactionDao.update(scheduledTransaction)
            }
        }
        scheduledTransaction.type = mScheduleType
        scheduledTransaction.repeatPeriod = mRepeatPeriod
        scheduledTransaction.repeatCount = mRepeatCount
        scheduledTransaction.nextPayDate = mNextPayDate!!
        scheduledTransaction.payedCount = mPayedCount
        scheduledTransaction.isBusinessDaysOnly = mBusinessDaysOnly
        scheduledTransaction.isExecuteAutomatically = mExecuteAutomatically
        scheduledTransaction.isGenerateNumber = mGenerateNumber
        mDatabase.scheduledTransactionDao.update(scheduledTransaction)
        if (scheduledTransaction.otherTransactionId != null && otherScheduledTransaction != null) {
            otherScheduledTransaction.type = ScheduleType.None
            otherScheduledTransaction.repeatPeriod = scheduledTransaction.repeatPeriod
            otherScheduledTransaction.repeatCount = scheduledTransaction.repeatCount
            otherScheduledTransaction.nextPayDate = scheduledTransaction.nextPayDate
            otherScheduledTransaction.payedCount = scheduledTransaction.payedCount
            otherScheduledTransaction.isBusinessDaysOnly = scheduledTransaction.isBusinessDaysOnly
            otherScheduledTransaction.isExecuteAutomatically =
                scheduledTransaction.isExecuteAutomatically
            otherScheduledTransaction.isGenerateNumber = scheduledTransaction.isGenerateNumber
            mDatabase.scheduledTransactionDao.update(otherScheduledTransaction)
        }
        GlobalBus.post(DataChangeNotification("ScheduledTransaction", scheduledTransaction))
        if (otherScheduledTransaction != null) {
            GlobalBus.post(
                DataChangeNotification(
                    "ScheduledTransaction",
                    otherScheduledTransaction
                )
            )
        }
        return scheduledTransaction.id
    }

    private fun saveSplits(transactionId: UUID) {
        val dao = mDatabase.transactionDao
        //adding splits
        for (i in mSplitsToAdd.indices) {
            mSplitsToAdd[i].id = emptyGuid()
            mSplitsToAdd[i].transactionId = transactionId
            dao.add(mSplitsToAdd[i])
            GlobalBus.post(DataChangeNotification("Split", mSplitsToAdd[i]))
        }
        //editing splits
        for (i in mSplitsToEdit.indices) {
            dao.update(mSplitsToEdit[i])
            GlobalBus.post(DataChangeNotification("Split", mSplitsToEdit[i]))
        }
        //removing splits
        for (i in mSplitsToDelete.indices) {
            dao.remove(mSplitsToDelete[i])
            GlobalBus.post(DataChangeNotification("Split", mSplitsToDelete[i]))
        }
    }

    private fun saveScheduledSplits(transactionId: UUID) {
        val dao = mDatabase.scheduledTransactionDao
        //adding splits
        for (i in mSplitsToAdd.indices) {
            val scheduledSplit = ScheduledSplit().apply {
                amount = mSplitsToAdd[i].amount
                categoryId = mSplitsToAdd[i].categoryId
                projectId = mSplitsToAdd[i].projectId
                memo = mSplitsToAdd[i].memo
                this.transactionId = transactionId
            }
            dao.add(scheduledSplit)
            GlobalBus.post(DataChangeNotification("ScheduledSplit", scheduledSplit))
        }
        //editing splits
        for (i in mSplitsToEdit.indices) {
            val (id, amount1, projectId, categoryId, memo) = mSplitsToEdit[i]
            val scheduledSplit = dao.getSplit(id)
            scheduledSplit!!.amount = amount1
            scheduledSplit.categoryId = categoryId
            scheduledSplit.projectId = projectId
            scheduledSplit.memo = memo
            dao.update(scheduledSplit)
            GlobalBus.post(DataChangeNotification("ScheduledSplit", scheduledSplit))
        }
        //removing splits
        for (i in mSplitsToDelete.indices) {
            dao.removeSplit(mSplitsToDelete[i].id)
            GlobalBus.post(DataChangeNotification("ScheduledSplit", mSplitsToDelete[i]))
        }
    }

    private fun saveImages(transactionId: UUID) {
        for (image in images2Add) {
            image.transactionId = transactionId
            mDatabase.transactionDao.add(image)
        }
        for (image in images2Delete) {
            mDatabase.transactionDao.remove(image)
        }
    }

    private fun processSave(context: Context) {
        mDatabase.runInTransaction {
            val oldTransaction =
                if (mTransactionId.isNotEmpty() && !mIsDuplicate && !mEditAndExecute) mDatabase.transactionDao[mTransactionId] else null
            val oldTransactionNotification = toNotification(mDatabase, oldTransaction)
            val transactionId: UUID
            val flag = _transactionLocationFlow.value
            val useLocation =
                mEditAndExecute && flag || !mIsScheduledTransaction && (flag || _editModeFlow.value)
            if (mCategory != null) {
                val preferences = PreferenceManager.getDefaultSharedPreferences(context)
                if (preferences.getBoolean("auto_correct_amount", true)) {
                    amount = if (mCategory!!.isIncome) {
                        mAmount!!.abs()
                    } else {
                        mAmount!!.abs().negate()
                    }
                }
            }
            if (!mIsScheduledTransaction || mEditAndExecute) {
                transactionId = saveTransaction(context)
                saveSplits(transactionId)
            } else {
                transactionId = saveScheduledTransaction()
                saveScheduledSplits(transactionId)
            }
            if (!mIsScheduledTransaction || mEditAndExecute) {
                val transaction = mDatabase.transactionDao[transactionId]
                //updating location
                if (mTransactionLocation != null) {
                    if (mTransactionLocation!!.id.isNotEmpty()) {
                        //updating existing location
                        mDatabase.transactionDao.update(mTransactionLocation!!)
                        if (transaction!!.otherTransactionId != null) {
                            mDatabase.transactionDao.getLocation(transaction.id)?.let { location ->
                                val otherLocation =
                                    mDatabase.transactionDao.getLocation(transaction.otherTransactionId!!)
                                if (otherLocation != null) {
                                    // Update location for other transaction by changing ids
                                    location.id = otherLocation.id
                                    location.transactionId = otherLocation.transactionId
                                    mDatabase.transactionDao.update(location)
                                } else {
                                    // Add location to other transaction by changing ids
                                    location.id = emptyGuid()
                                    location.transactionId = transaction.otherTransactionId!!
                                    mDatabase.transactionDao.add(location)
                                }
                            }
                        }
                    } else {
                        //there was no location before
                        mTransactionLocation!!.transactionId = transactionId
                        mDatabase.transactionDao.add(mTransactionLocation!!)
                        if (transaction!!.otherTransactionId != null) {
                            val otherLocation = mDatabase.transactionDao.getLocation(transactionId)
                            otherLocation!!.id = emptyGuid()
                            otherLocation.transactionId = transaction.otherTransactionId!!
                            mDatabase.transactionDao.add(otherLocation)
                        }
                    }
                } else if (useLocation && mLocation != null && !shouldRemoveLocation) {
                    mTransactionLocation = TransactionLocation()
                    mTransactionLocation!!.transactionId = transactionId
                    mTransactionLocation!!.latitude = mLocation!!.latitude
                    mTransactionLocation!!.longitude = mLocation!!.longitude
                    mTransactionLocation!!.accuracy = mLocation!!.accuracy.toDouble()
                    if (mLocation!!.hasAltitude()) {
                        mTransactionLocation!!.altitude = mLocation!!.altitude
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            if (mLocation!!.hasVerticalAccuracy()) {
                                mTransactionLocation!!.altitudeAccuracy =
                                    mLocation!!.verticalAccuracyMeters.toDouble()
                            }
                        }
                    }
                    mTransactionLocation!!.locationSource = when (mLocation!!.provider) {
                        LocationManager.GPS_PROVIDER -> LocationSourceEnum.Satellite
                        LocationManager.NETWORK_PROVIDER -> LocationSourceEnum.Cellular
                        "fused" -> LocationSourceEnum.Unknown
                        else -> LocationSourceEnum.Unknown
                    }
                    mDatabase.transactionDao.add(mTransactionLocation!!)
                    if (transaction!!.otherTransactionId != null) {
                        mTransactionLocation!!.transactionId = transaction.otherTransactionId!!
                        mDatabase.transactionDao.add(mTransactionLocation!!)
                    }
                } else if (shouldRemoveLocation) {
                    mDatabase.transactionDao.removeLocation(mTransactionId)
                }

                //Updating images
                saveImages(transaction!!.id)
                if (transaction.otherTransactionId != null) {
                    saveImages(transaction.otherTransactionId!!)
                }
                val newTransactionNotification = toNotification(mDatabase, transaction)
                GlobalBus.post(
                    TransactionNotificationPair(
                        oldTransactionNotification,
                        newTransactionNotification
                    )
                )
            }
            if (mIsScheduledTransaction) {
                val id = if (mEditAndExecute) mTransactionId else transactionId
                val scheduledTransaction =
                    mDatabase.scheduledTransactionDao[id] ?: return@runInTransaction
                val otherScheduledTransaction = mDatabase.scheduledTransactionDao.getOther(id)
                var scheduledSplits: MutableList<ScheduledSplit> = ArrayList()
                if (mEditAndExecute) {
                    for ((_, amount1, projectId, categoryId, memo) in mDatabase.transactionDao.getSplits(
                        transactionId
                    )) {
                        val scheduledSplit = ScheduledSplit()
                        scheduledSplit.amount = amount1
                        scheduledSplit.categoryId = categoryId
                        scheduledSplit.projectId = projectId
                        scheduledSplit.memo = memo
                        scheduledSplit.transactionId = mTransactionId
                        scheduledSplits.add(scheduledSplit)
                    }
                    scheduledTransaction.skip(mDatabase, otherScheduledTransaction)
                } else {
                    scheduledSplits =
                        mDatabase.scheduledTransactionDao.getSplits(id).toMutableList()
                }

                //Updating history
                val editMode =
                    if (mEditAndExecute) ScheduleEditHistory.EditAndExecute else if (mTransactionId.isNotEmpty()) ScheduleEditHistory.Edit else ScheduleEditHistory.Create
                if (mEditAndExecute) {
                    mDatabase.transactionDao[transactionId]?.let { transaction ->
                        scheduledTransaction.accountId = transaction.accountId
                        scheduledTransaction.amount = transaction.amount
                        scheduledTransaction.memo = transaction.memo
                        scheduledTransaction.contact = transaction.contact
                        scheduledTransaction.receiverId = transaction.receiverId
                        scheduledTransaction.categoryId = transaction.categoryId
                        scheduledTransaction.projectId = transaction.projectId
                        scheduledTransaction.isConfirmed = transaction.isConfirmed
                        scheduledTransaction.number = transaction.number
                        if (otherScheduledTransaction != null && transaction.otherTransactionId != null)
                            mDatabase.transactionDao[transaction.otherTransactionId!!]?.let { otherTransaction ->
                                otherScheduledTransaction.accountId = otherTransaction.accountId
                                otherScheduledTransaction.amount = otherTransaction.amount
                                otherScheduledTransaction.memo = otherTransaction.memo
                                otherScheduledTransaction.contact = otherTransaction.contact
                                otherScheduledTransaction.receiverId = otherTransaction.receiverId
                                otherScheduledTransaction.categoryId = otherTransaction.categoryId
                                otherScheduledTransaction.projectId = otherTransaction.projectId
                                otherScheduledTransaction.isConfirmed = otherTransaction.isConfirmed
                                otherScheduledTransaction.number = otherTransaction.number
                            }
                    }
                }
                scheduledTransaction.updateHistory(
                    mDatabase,
                    otherScheduledTransaction,
                    scheduledSplits,
                    editMode
                )
                if (scheduledTransaction.isNothingToExecute()) {
                    scheduledTransaction.updateHistory(
                        mDatabase,
                        otherScheduledTransaction,
                        scheduledSplits,
                        ScheduleEditHistory.NothingToExecute
                    )
                }
            }
            //        mHasChangedData.setValue(false);
        }
    }

    private fun raiseChanged() {
        _hasChangedFlow.update { true }
    }

    private fun raiseDate() {
        viewModelScope.launch {
            _dateFlow.emit(mDate)
        }
    }

    private fun raiseReceiver() {
        viewModelScope.launch {
            mReceiverFlow.emit(mReceiver)
        }
    }

    private fun raiseCategory() = viewModelScope.launch {
        mCategoryDataFlow.emit(
            when {
                mCategory != null -> CategoryData.Category(mCategory!!)
                mOtherAccount != null -> CategoryData.Transfer(mOtherAccount!!)
                mSplits.isNotEmpty() -> CategoryData.Splits()
                else -> null
            }
        )
    }

    private fun raiseProject() = viewModelScope.launch {
        mProjectDataFlow.emit(
            when {
                mProject != null -> ProjectData.Project(mProject!!)
                mSplits.isNotEmpty() -> ProjectData.Splits()
                else -> null
            }
        )
    }

    private fun raiseAmount() {
        viewModelScope.launch {
            mAmountFlow.emit(mAmount)
        }
    }

    private suspend fun raiseAccount() {
        refreshCurrentCurrency()
        if (mAccount!!.balance == null) {
            val balance = mDatabase.accountDao.getBalance(mAccount!!.id)
            mAccount!!.balance = balance
            mDatabase.accountDao.update(mAccount!!)
        }
        mAccountFlow.emit(mAccount!!)
        raiseAmount()
    }

    private suspend fun refreshCurrentCurrency() {
        if (mAccount != null)
            mCurrency = mDatabase.currencyDao.getForAccountFlow(mAccount!!.id).first()
        if (mCurrency == null) {
            mCurrency = mDatabase.currencyRepo.mainCurrency.first()
        }
    }

    private fun raiseMemo() {
        viewModelScope.launch {
            _memoFlow.emit(mMemo.removeLineBreaks())
        }
    }

    private fun raiseNumber() {
        viewModelScope.launch {
            _numberFlow.emit(mNumber)
        }
    }

    private fun raiseConfirmed() {
        viewModelScope.launch {
            _isConfirmedFlow.emit(mConfirmed)
        }
    }

    private fun raiseContact() {
        viewModelScope.launch {
            _contactFlow.emit(mContact)
        }
    }

    private fun raiseSplits() {
        viewModelScope.launch {
            _splitsFlow.emit(mSplits.toList())
        }
        raiseSplitsSum()
    }

    private fun raiseImages() {
        viewModelScope.launch {
            _imagesFlow.emit(images.toList())
        }
    }

    private fun raiseTags() {
        viewModelScope.launch {
            _tagsFlow.emit(tagsList.toList())
        }
    }

    fun generateNextNumber() {
        setNumber(getNextNumber(mAccount?.id ?: emptyGuid()))
    }

    private fun getNextNumber(accountId: UUID): String? {
        val numberText = mDatabase.transactionDao.getLatestNumber(accountId)
        if (!numberText.isNullOrBlank()) {
            try {
                val number = numberText.toInt() + 1
                return number.toString()
            } catch (ignored: NumberFormatException) {
            }
        }
        return numberText
    }

    private fun fillDataFromReceiver(receiver: Receiver?, context: Context) {
        if (PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
            && mReceiver == null && mTransactionId.isEmpty() && !mIsScheduledTransaction
        ) {
            val transaction =
                mDatabase.transactionDao.getLatestTransactionForReceiver(receiver!!.id)
            if (transaction != null) {
                val helper = AutoFillingFieldsHelper(
                    PreferenceManager.getDefaultSharedPreferences(context)
                        .getString(PreferencesHelper.AUTO_FILLING_FIELDS, null)
                )
                //Account
                if (!mAccountChanged && (helper.allFields() || helper.account())) {
                    val account = mDatabase.accountDao[transaction.accountId]
                    if (mAccount!!.id != account!!.id) {
                        setNumber("")
                    }
                    this.account = account
                    viewModelScope.launch {
                        raiseAccount()
                    }
                }
                //Amount
                if (mAmount!!.compareTo(BigDecimal.ZERO) == 0 && (helper.allFields() || helper.amount())) {
                    amount = transaction.amount
                }
                val interrupt =
                    mCategory != null || mOtherAccount != null || mProject != null || !mContact.isNullOrBlank() || !mMemo.isNullOrBlank()
                if (!interrupt) {
                    if (!hasSplits()) {
                        //Category
                        if (helper.allFields() || helper.category()) {
                            if (transaction.categoryId != null && mCategory == null) {
                                val category = mDatabase.categoryDao[transaction.categoryId]
                                setCategory(category, context)
                                if (PreferenceManager.getDefaultSharedPreferences(context)
                                        .getBoolean("auto_correct_amount", true)
                                ) {
                                    amount = if (category!!.isIncome) {
                                        mAmount!!.abs()
                                    } else {
                                        mAmount!!.abs().negate()
                                    }
                                }
                            } else if (transaction.otherTransactionId != null && mOtherAccount == null) {
                                val otherTransaction =
                                    mDatabase.transactionDao[transaction.otherTransactionId!!]
                                val account = mDatabase.accountDao[otherTransaction!!.accountId]
                                otherAccount = account
                            }
                        }
                        //Project
                        if (mProject == null && transaction.projectId != null && (helper.allFields() || helper.project())) {
                            val project = mDatabase.projectDao[transaction.projectId]
                            this.project = project
                        }
                        //Splits
                        if (helper.allFields() || helper.splits()) {
                            val splits: List<Split> =
                                mDatabase.transactionDao.getSplits(transaction.id)
                            if (splits.isNotEmpty()) {
                                resetSplits()
                                addSplits(splits.map { it.copy(id = emptyGuid()) })
                            }
                        }
                    }
                    //Memo
                    if (transaction.memo != null && !transaction.memo.isNullOrBlank() && (helper.allFields() || helper.memo())) {
                        setMemo(transaction.memo.removeLineBreaks())
                    }
                    //Contact
                    if (transaction.contact != null && !transaction.contact.isNullOrBlank() && (helper.allFields() || helper.contact())) {
                        setContact(transaction.contact)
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

    private fun raiseSplitsSum() {
        val sum = mSplits.sumOf { it.amount }
        _splitsSumFlow.update { sum }
        //Calculating extra
        val extra = mAmount!!.subtract(sum)
        _splitsExtraFlow.update { extra.abs() }
        val exceeded = (mAmount!! > BigDecimal.ZERO && extra < BigDecimal.ZERO
                || mAmount!! < BigDecimal.ZERO && extra > BigDecimal.ZERO)
        _splitsExceededFlow.update { exceeded }
        _splitsHasExtraFlow.update {
            mSplits.isNotEmpty() && extra.abs() > BigDecimal.valueOf(1e-6)
        }
        _splitsSplitAmountFlow.update {
            mSplits.size > 1 && extra.abs() > BigDecimal.valueOf(1e-6)
        }
    }

    /**
     * If split sum does not equal to transaction amount and number of split is 2 or more,
     * then this will split the rest over all splits
     */
    fun shareSplit() {
        val sum = mSplits.sumOf { it.amount }
        val extra = mAmount!!.subtract(sum)
        if (extra.compareTo(BigDecimal.ZERO) == 0)
            return

        val portion = extra.divide(
            mSplits.size.toBigDecimal(),
            mCurrency?.digits ?: 2,
            RoundingMode.HALF_EVEN
        )
        mSplits.forEach { it.amount += portion }
        mSplits.last().amount += mAmount!!.subtract(mSplits.sumOf { it.amount })
        raiseSplits()
    }

    /**
     * Change transaction amount to split sum if split sum does not equal transaction amount
     */
    fun changeAmountToSplitSum() {
        val sum = mSplits.sumOf { it.amount }
        val extra = mAmount!!.subtract(sum)
        if (extra.compareTo(BigDecimal.ZERO) == 0)
            return

        this.amount = sum
    }

    /**
     * Creates new splits with the amount that equals to difference between split sum and transaction amount
     */
    fun newSplitWithExtra() {
        val sum = mSplits.sumOf { it.amount }
        val extra = mAmount!!.subtract(sum)
        if (extra.compareTo(BigDecimal.ZERO) == 0)
            return

        addSplit(Split(amount = extra))
    }

    //Scheduled transaction methods
    private var mScheduleType = ScheduleType.None
    private var mRepeatPeriod: Int? = null
    private var mRepeatCount: Int? = null
    private var mNextPayDate: Date? = null
    private var mPayedCount = 0
    private var mBusinessDaysOnly = false
    private var mExecuteAutomatically = false
    private var mGenerateNumber = false
    private val _scheduleTypeFlow = MutableStateFlow(ScheduleType.None)
    private val _repeatCountFlow = MutableStateFlow("")
    private val _repeatPeriodFlow = MutableStateFlow("")
    private val _businessDaysOnlyFlow = MutableStateFlow(false)
    private val _executeAutomaticallyFlow = MutableStateFlow(false)
    private val _generateNumberFlow = MutableStateFlow(false)

    fun scheduleType() = _scheduleTypeFlow.asStateFlow()
    fun repeatCount() = _repeatCountFlow.asStateFlow()
    fun repeatPeriod() = _repeatPeriodFlow.asStateFlow()
    fun businessDaysOnly() = _businessDaysOnlyFlow.asStateFlow()
    fun executeAutomatically() = _executeAutomaticallyFlow.asStateFlow()
    fun generateNumber() = _generateNumberFlow.asStateFlow()

    var repeatPeriod: Int?
        get() = mRepeatPeriod
        set(count) {
            if (mRepeatPeriod != count) {
                mRepeatPeriod = count
                updateNextPayDate()
                raiseRepeatPeriod()
                raiseChanged()
            }
        }

    fun setScheduleType(type: ScheduleType) {
        if (mScheduleType !== type) {
            mScheduleType = type
            mRepeatPeriod = null
            mRepeatCount = null
            updateNextPayDate()
            raiseScheduleType()
            raiseRepeatPeriod()
            raiseRepeatCount()
            raiseChanged()
        }
    }

    fun setRepeatCount(count: Int?) {
        if (mRepeatCount != count) {
            mRepeatCount = count
            raiseRepeatCount()
            raiseChanged()
        }
    }

    fun setBusinessDaysOnly(flag: Boolean) {
        if (mBusinessDaysOnly != flag) {
            mBusinessDaysOnly = flag
            updateNextPayDate()
            raiseBusinessDaysOnly()
            raiseChanged()
        }
    }

    fun setExecuteAutomatically(flag: Boolean) {
        if (mExecuteAutomatically != flag) {
            mExecuteAutomatically = flag
            raiseExecuteAutomatically()
            raiseChanged()
        }
    }

    fun setGenerateNumber(flag: Boolean) {
        if (mGenerateNumber != flag) {
            mGenerateNumber = flag
            raiseGenerateNumber()
            raiseChanged()
        }
    }

    private fun raiseScheduleType() {
        _scheduleTypeFlow.update { mScheduleType }
    }

    private fun raiseRepeatCount() {
        _repeatCountFlow.update { mRepeatCount?.toString() ?: "" }
    }

    private fun raiseRepeatPeriod() {
        _repeatPeriodFlow.update { mRepeatPeriod?.toString() ?: "" }
    }

    private fun raiseBusinessDaysOnly() {
        _businessDaysOnlyFlow.update { mBusinessDaysOnly }
    }

    private fun raiseExecuteAutomatically() {
        _executeAutomaticallyFlow.update { mExecuteAutomatically }
    }

    private fun raiseGenerateNumber() {
        _generateNumberFlow.update { mGenerateNumber }
    }

    private fun updateNextPayDate() {
        mNextPayDate = mScheduleType.getNextPayDate(
            mDate,
            mDate,
            mPayedCount,
            mRepeatPeriod,
            mBusinessDaysOnly
        )
    }

    private fun readImages(transactionId: UUID): MutableList<TransactionImage> {
        val images: MutableList<TransactionImage> = ArrayList()
        val cursor = mDatabase.query(
            "SELECT TransactionImageID, Note, length(Image) FROM TransactionImage WHERE ParentTransactionTransactionID=?",
            arrayOf(transactionId.asString())
        )
        while (cursor.moveToNext()) {
            val image = TransactionImage().apply {
                id = cursor.getUUID(0)!!
                this.transactionId = transactionId
                note = cursor.getString(1)
                image = readImage(id, cursor.getInt(2))
            }
            images.add(image)
        }
        return images
    }

    private fun readImage(imageId: UUID, size: Int): ByteArray {
        //Reading with 1Mb buffer
        val image = ByteArray(size)
        var start = 0
        while (start < size) {
            val length = min(1024 * 1024, size - start)
            val cursor = mDatabase.query(
                "SELECT substr(Image,?,?) FROM TransactionImage WHERE TransactionImageID=?",
                arrayOf(start + 1, length, imageId.asString())
            )
            cursor.moveToNext()
            val blob = cursor.getBlob(0)
            System.arraycopy(blob, 0, image, start, blob.size)
            start += length
        }
        return image
    }
}
