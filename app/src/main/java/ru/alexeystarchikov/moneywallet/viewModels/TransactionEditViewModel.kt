package ru.alexeystarchikov.moneywallet.viewModels

import android.app.Application
import android.content.DialogInterface
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.preference.PreferenceManager
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_ACCOUNT_ID
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_AMOUNT
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_DATE
import ru.alexeystarchikov.moneywallet.TransactionFragment.Companion.ARG_RECEIPT_INFO
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.CurrencyTransferDialogFragment
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper.processTemplates
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.*
import javax.inject.Inject
import kotlin.collections.ArrayList
import kotlin.math.min

class TransactionEditViewModel @Inject constructor(
    application: Application,
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus
) : AndroidViewModel(application) {
    private val mEditModeData = MutableLiveData<Boolean>()
    private val mAccountTextData = MutableLiveData<String>()
    private val mReceiverTextData = MutableLiveData<String>()
    private val mCategoryTextData = MutableLiveData<String?>()
    private val mProjectTextData = MutableLiveData<String?>()
    private val mAmountTextData = MutableLiveData<String>()
    private val mAccountBalanceTextData = MutableLiveData<String>()
    private val mMemoData = MutableLiveData<String?>()
    private val mNumberData = MutableLiveData<String?>()
    private val mContactData = MutableLiveData<String?>()

    //Should start GPS tracking
    private val canTrackLocationData = MutableLiveData<Boolean>()

    //Transaction location switch state
    private val transactionLocationData = MutableLiveData<Boolean?>()

    //Does transaction have location data or not
    private val hasLocationData = MutableLiveData<Boolean>()

    //Able to change location manually
    private val canChangeLocationData = MutableLiveData<Boolean?>()
    private val changeLocationExistingTransactionData = MutableLiveData<Boolean?>()
    private val mDateData = MutableLiveData<Date>()
    private val mIsConfirmedData = MutableLiveData<Boolean>()
    private val mHasChangedData = MutableLiveData<Boolean>()
    private val mSplitsData = MutableLiveData<List<Split>>()
    private val mImagesData = MutableLiveData<List<TransactionImage>?>()
    private val tagsData = MutableLiveData<List<String>>()
    private val mSplitsSumData = MutableLiveData<String>()
    private val mSplitsExtraData = MutableLiveData<String>()
    private val mSplitsExceededData = MutableLiveData<Boolean>()
    private val mSplitsHasExtraData = MutableLiveData<Boolean>()
    private val mSplitsSplitAmount = MutableLiveData<Boolean>()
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

    fun init(
        transactionId: UUID,
        isDuplicate: Boolean,
        schedule: Boolean,
        isScheduledTransaction: Boolean,
        editAndExecute: Boolean,
        arguments: Bundle,
        autoGenerateNumber: Boolean
    ) {
        mLocation = null
        shouldRemoveLocation = false
        mHasChangedData.postValue(false)
        mAccountChanged = false
        mTransactionId = transactionId
        mIsScheduledTransaction = isScheduledTransaction
        mIsDuplicate = isDuplicate
        mEditAndExecute = editAndExecute
        isEditMode = transactionId.isNotEmpty() && !isDuplicate && !editAndExecute && !schedule
        mEditModeData.postValue(isEditMode)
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
        val preferences = PreferenceManager.getDefaultSharedPreferences(getApplication())
        if (mTransactionId.isNotEmpty()) {
            if (!isScheduledTransaction) {
                if (!isDuplicate) {
                    mTransactionLocation = mDatabase.transactionDao.getLocation(mTransactionId)
                }
                transaction = mDatabase.transactionDao[mTransactionId]
                mSplits.addAll(mDatabase.transactionDao.getSplits(mTransactionId))
                if (transaction!!.otherTransactionId != null) {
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
                        getApplication(),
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
                            getApplication(),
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
                PreferencesHelper.getLastUsedAccountId(preferences, mDatabase)
            }
            if (accountId.isNotEmpty()) {
                transaction.accountId = mDatabase.accountDao[accountId]!!.id
            } else {
                val accounts = mDatabase.accountDao.all()
                if (accounts.isNotEmpty()) {
                    transaction.accountId = accounts[0].id
                } else {
                    AlertDialog.Builder(getApplication())
                        .setTitle(R.string.transaction_editor_no_accounts_title)
                        .setMessage(R.string.transaction_editor_no_accounts_message)
                        .setNeutralButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> (getApplication<Application>() as App).activity!!.onBackPressedDispatcher.onBackPressed() }
                        .show()
                }
            }
            transaction.amount = BigDecimal.ZERO
            transaction.date = Calendar.getInstance(Locale.getDefault()).time
            if (arguments.containsKey(ARG_DATE)) {
                val value: Any? = arguments.getSerializable(ARG_DATE)
                if (value != null) {
                    transaction.date = (value as Date?)!!
                }
            }
            if (arguments.containsKey(ARG_AMOUNT)) {
                val value: Any? = arguments.getSerializable(ARG_AMOUNT)
                if (value != null) {
                    transaction.amount = (value as BigDecimal?)!!
                }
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
        mOtherAmount = if (transaction.otherTransactionId != null) {
            val otherTransaction =
                mDatabase.transactionDao.getOther(transaction.otherTransactionId!!)
            otherTransaction?.amount ?: mAmount!!.negate()
        } else {
            mAmount!!.negate()
        }
        if (mAutoGenerateNumber && (mTransactionId.isEmpty() || mEditAndExecute)) {
            mNumber = getNextNumber(mAccount?.id ?: emptyGuid())
        }
        raiseDate()
        raiseAccount()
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
            updateNextPayDate()
        }
        val useLocationByDefault =
            preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true)
        canTrackLocationData.postValue(useLocationByDefault && !isEditMode && !isScheduledMode)
        transactionLocationData.postValue(useLocationByDefault)
        val hasLocation = mTransactionLocation?.id?.isNotEmpty() == true
        hasLocationData.postValue(isEditMode && hasLocation)
        canChangeLocationData.postValue(!isScheduledMode && (!isEditMode && useLocationByDefault || isEditMode && hasLocation))
        changeLocationExistingTransactionData.postValue(!isScheduledMode && isEditMode && !hasLocation)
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
        mAccount = mDatabase.accountDao[transaction.accountId]
        raiseAccount()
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
        }

    var account: Account?
        get() = mAccount
        set(account) {
            if (mAccount!!.id != account!!.id) {
                mAccountChanged = true
                mAccount = account
                if (mAutoGenerateNumber && (mTransactionId.isEmpty() || mEditAndExecute)) {
                    mNumber = getNextNumber(mAccount?.id ?: emptyGuid())
                    raiseNumber()
                } else {
                    setNumber("")
                }
                raiseAccount()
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

    fun accountText(): LiveData<String> = mAccountTextData

    fun receiverText(): LiveData<String> = mReceiverTextData

    fun accountBalanceText(): LiveData<String> = mAccountBalanceTextData

    fun categoryText(): LiveData<String?> = mCategoryTextData

    fun projectText(): LiveData<String?> = mProjectTextData

    fun amountText(): LiveData<String> = mAmountTextData

    fun editMode(): LiveData<Boolean> = mEditModeData

    fun date(): LiveData<Date> = mDateData

    fun hasSplits(): Boolean = mSplits.isNotEmpty()

    fun contact(): LiveData<String?> = mContactData

    fun canTrackLocation(): LiveData<Boolean> = canTrackLocationData

    fun hasChanged(): LiveData<Boolean> = mHasChangedData

    fun transactionLocation(): LiveData<Boolean?> = transactionLocationData

    fun hasLocation(): LiveData<Boolean> = hasLocationData

    fun canChangeLocation(): LiveData<Boolean?> = canChangeLocationData

    fun changeLocationExistingTransaction(): LiveData<Boolean?> =
        changeLocationExistingTransactionData

    fun memo(): LiveData<String?> = mMemoData

    fun number(): LiveData<String?> = mNumberData

    fun confirmed(): LiveData<Boolean> = mIsConfirmedData

    fun splitsSum(): LiveData<String> = mSplitsSumData

    fun splitsExtra(): LiveData<String> = mSplitsExtraData

    fun splitsHasExtra(): LiveData<Boolean> = mSplitsHasExtraData

    fun splitsSplitAmount(): LiveData<Boolean> = mSplitsSplitAmount

    fun splitsExceeded(): LiveData<Boolean> = mSplitsExceededData

    fun splits(): LiveData<List<Split>> = mSplitsData

    fun images(): LiveData<List<TransactionImage>?> = mImagesData

    fun tags(): LiveData<List<String>> = tagsData

    val currency: Currency?
        get() {
            if (mCurrency == null) {
                refreshCurrentCurrency()
            }
            return mCurrency
        }
    var category: Category?
        get() = mCategory
        set(category) {
            resetSplits()
            if (mCategory?.id != category?.id) {
                mOtherAccount = null
                mCategory = category
                raiseCategory()
                raiseChanged()
                if (category != null) {
                    val preferences =
                        PreferenceManager.getDefaultSharedPreferences(getApplication())
                    if (preferences.getBoolean("auto_correct_amount", true)) {
                        amount = if (category.isIncome) {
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
                if (mOtherAmount == null || mAmount!!.abs().compareTo(mOtherAmount!!.abs()) == 0) {
                    mOtherAmount = amount.negate()
                }
                raiseAmount()
                raiseSplitsSum()
                raiseChanged()
            }
        }
    var receiver: Receiver?
        get() = mReceiver
        set(receiver) {
            if (mReceiver?.id != receiver?.id) {
                fillDataFromReceiver(receiver)
                mReceiver = receiver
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
            if (tagsList.toTypedArray().contentEquals(value.toTypedArray())) return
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
        val prevValue = transactionLocationData.value != null && transactionLocationData.value!!
        if (prevValue != useLocation) {
            transactionLocationData.postValue(useLocation)
            canTrackLocationData.postValue(!isEditMode && useLocation)
            if (!isEditMode) {
                canChangeLocationData.postValue(useLocation)
            }
            changeLocationExistingTransactionData.postValue(false)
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
        hasLocationData.postValue(true)
        canChangeLocationData.postValue(true)
        changeLocationExistingTransactionData.postValue(false)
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
            if (canChangeLocationData.value == null)
                return

            if (mLocation == null && location != null) canChangeLocationData.postValue(
                canChangeLocationData.value
            )
            mLocation = location
        }

    fun removeLocation() {
        shouldRemoveLocation = true
        mTransactionLocation = null
        hasLocationData.postValue(false)
        canChangeLocationData.postValue(false)
        changeLocationExistingTransactionData.postValue(!isScheduledMode)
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

    fun save(): Single<Boolean> {
        //checking canSave
        if (!canSave()) {
            return Single.just(false)
        }

        //Checking for currency transfer
        if (mOtherAccount != null) {
            val otherCurrency = mDatabase.currencyDao[mOtherAccount!!.currencyId]
            if (mCurrency?.id != otherCurrency?.id) {
                return CurrencyTransferDialogFragment.transfer(
                    ((getApplication<Application>() as App).activity as FragmentActivity?)!!.supportFragmentManager,
                    mAmount,
                    mCurrency!!.id,
                    otherCurrency!!.id
                )
                    .doOnSuccess { setOtherAmount(it) }
                    .toSingle()
                    .map { it.compareTo(BigDecimal.ZERO) != 0 }
                    .doOnSuccess { processSave() }
                    .onErrorResumeWith(Single.just(false))
            }
        }
        processSave()
        return Single.just(true)
    }

    private fun canSave(): Boolean {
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
                    getApplication(),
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
                getApplication(),
                R.string.split_sum_not_matches_transaction,
                Toast.LENGTH_LONG
            ).show()
        }
        return !hasSplits() || splitsSum.compareTo(mAmount) == 0
    }

    private fun saveTransaction(): UUID {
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
                mOtherAmount = mOtherAmount!!.abs()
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
        updateAllWidgets(getApplication())
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Transaction", transaction)
        )
        if (otherTransaction != null) {
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Transaction", otherTransaction)
            )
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
                    mOtherAmount = mOtherAmount!!.abs()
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
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("ScheduledTransaction", scheduledTransaction)
        )
        if (otherScheduledTransaction != null) {
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("ScheduledTransaction", otherScheduledTransaction)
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
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Split", mSplitsToAdd[i])
            )
        }
        //editing splits
        for (i in mSplitsToEdit.indices) {
            dao.update(mSplitsToEdit[i])
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Split", mSplitsToEdit[i])
            )
        }
        //removing splits
        for (i in mSplitsToDelete.indices) {
            dao.remove(mSplitsToDelete[i])
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Split", mSplitsToDelete[i])
            )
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
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("ScheduledSplit", scheduledSplit)
            )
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
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("ScheduledSplit", scheduledSplit)
            )
        }
        //removing splits
        for (i in mSplitsToDelete.indices) {
            dao.removeSplit(mSplitsToDelete[i].id)
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("ScheduledSplit", mSplitsToDelete[i])
            )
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

    private fun processSave() {
        val oldTransaction =
            if (mTransactionId.isNotEmpty() && !mIsDuplicate && !mEditAndExecute) mDatabase.transactionDao[mTransactionId] else null
        val oldTransactionNotification = toNotification(mDatabase, oldTransaction)
        val transactionId: UUID
        val flag = transactionLocationData.value != null && transactionLocationData.value!!
        val useLocation =
            mEditAndExecute && flag || !mIsScheduledTransaction && (flag || mEditModeData.value != null && mEditModeData.value!!)
        if (mCategory != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(getApplication())
            if (preferences.getBoolean("auto_correct_amount", true)) {
                amount = if (mCategory!!.isIncome) {
                    mAmount!!.abs()
                } else {
                    mAmount!!.abs().negate()
                }
            }
        }
        if (!mIsScheduledTransaction || mEditAndExecute) {
            transactionId = saveTransaction()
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
            eventBus.publish(
                TRANSACTION_NOTIFICATION_EVENT,
                TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
            )
        }
        if (mIsScheduledTransaction) {
            val id = if (mEditAndExecute) mTransactionId else transactionId
            val scheduledTransaction = mDatabase.scheduledTransactionDao[id] ?: return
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
                scheduledSplits = mDatabase.scheduledTransactionDao.getSplits(id).toMutableList()
            }

            //Updating history
            val editMode =
                if (mEditAndExecute) ScheduleEditHistory.EditAndExecute else if (mTransactionId.isNotEmpty()) ScheduleEditHistory.Edit else ScheduleEditHistory.Create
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

    private fun raiseChanged() {
        mHasChangedData.postValue(true)
    }

    private fun raiseDate() {
        mDateData.postValue(mDate)
    }

    private fun raiseReceiver() {
        if (mReceiver != null) {
            mReceiverTextData.postValue(mReceiver!!.name)
        } else {
            mReceiverTextData.postValue(getString(R.string.EmptyText))
        }
    }

    private fun raiseCategory() {
        when {
            mCategory != null -> {
                mCategoryTextData.postValue(mCategory!!.fullName)
            }
            mOtherAccount != null -> {
                mCategoryTextData.postValue(String.format("[%s]", mOtherAccount!!.name))
            }
            mSplits.isNotEmpty() -> {
                mCategoryTextData.postValue(getString(R.string.SplitText))
            }
            else -> {
                mCategoryTextData.postValue(getString(R.string.EmptyText))
            }
        }
    }

    private fun raiseProject() {
        when {
            mProject != null -> {
                mProjectTextData.postValue(mProject!!.fullName)
            }
            mSplits.isNotEmpty() -> {
                mProjectTextData.postValue(getString(R.string.SplitText))
            }
            else -> {
                mProjectTextData.postValue(getString(R.string.EmptyText))
            }
        }
    }

    private fun raiseAmount() {
        mAmountTextData.postValue(mCurrency?.amountToText(mAmount))
    }

    private fun raiseAccount() {
        refreshCurrentCurrency()
        mAccountTextData.postValue(mAccount!!.name)
        if (mAccount!!.balance == null) {
            val balance = mDatabase.accountDao.getBalance(mAccount!!.id)
            mAccount!!.balance = balance
            mDatabase.accountDao.update(mAccount!!)
        }
        mCurrency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(getApplication()))
        mAccountBalanceTextData.postValue(mCurrency?.amountToText(mAccount!!.balance))
        raiseAmount()
    }

    private fun refreshCurrentCurrency() {
        if (mAccount != null) mCurrency = mDatabase.currencyDao.getForAccount(mAccount!!.id)
        if (mCurrency == null) {
            mCurrency = mDatabase.currencyDao.mainCurrency
        }
    }

    private fun raiseMemo() {
        mMemoData.postValue(mMemo.removeLineBreaks())
    }

    private fun raiseNumber() {
        mNumberData.postValue(mNumber)
    }

    private fun raiseConfirmed() {
        mIsConfirmedData.postValue(mConfirmed)
    }

    private fun raiseContact() {
        mContactData.postValue(mContact)
    }

    private fun raiseSplits() {
        mSplitsData.postValue(mSplits)
        raiseSplitsSum()
    }

    private fun raiseImages() {
        mImagesData.postValue(images)
    }

    private fun raiseTags() {
        tagsData.postValue(tagsList)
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

    private fun fillDataFromReceiver(receiver: Receiver?) {
        if (PreferenceManager.getDefaultSharedPreferences(getApplication())
                .getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
            && mReceiver == null && mTransactionId.isEmpty() && !mIsScheduledTransaction
        ) {
            val transaction =
                mDatabase.transactionDao.getLatestTransactionForReceiver(receiver!!.id)
            if (transaction != null) {
                val helper = AutoFillingFieldsHelper(
                    PreferenceManager.getDefaultSharedPreferences(getApplication())
                        .getString(PreferencesHelper.AUTO_FILLING_FIELDS, null)
                )
                //Account
                if (!mAccountChanged && (helper.allFields() || helper.account())) {
                    val account = mDatabase.accountDao[transaction.accountId]
                    if (mAccount!!.id != account!!.id) {
                        setNumber("")
                    }
                    this.account = account
                    raiseAccount()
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
                                this.category = category
                                if (PreferenceManager.getDefaultSharedPreferences(getApplication())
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
        var sum = BigDecimal.ZERO
        for ((_, amount1) in mSplits) {
            sum = sum.add(amount1)
        }
        if (mCurrency != null) {
            mSplitsSumData.postValue(mCurrency!!.amountToText(sum))
            //Calculating extra
            val extra = mAmount!!.subtract(sum)
            mSplitsExtraData.postValue(mCurrency!!.amountToText(extra.abs()))
            val exceeded = (mAmount!! > BigDecimal.ZERO && extra < BigDecimal.ZERO
                    || mAmount!! < BigDecimal.ZERO && extra > BigDecimal.ZERO)
            mSplitsExceededData.postValue(exceeded)
            mSplitsHasExtraData.postValue(mSplits.isNotEmpty() && extra.compareTo(BigDecimal.ZERO) != 0)
            mSplitsSplitAmount.postValue(mSplits.size > 1 && extra.compareTo(BigDecimal.ZERO) != 0)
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
    private val mScheduleTypeData = MutableLiveData<ScheduleType>()
    private val mRepeatCountData = MutableLiveData<String>()
    private val mRepeatPeriodData = MutableLiveData<String>()
    private val mBusinessDaysOnlyData = MutableLiveData<Boolean>()
    private val mExecuteAutomaticallyData = MutableLiveData<Boolean>()
    private val mGenerateNumberData = MutableLiveData<Boolean>()
    fun scheduleType(): LiveData<ScheduleType> {
        return mScheduleTypeData
    }

    fun repeatCount(): LiveData<String> {
        return mRepeatCountData
    }

    fun repeatPeriod(): LiveData<String> {
        return mRepeatPeriodData
    }

    fun businessDaysOnly(): LiveData<Boolean> {
        return mBusinessDaysOnlyData
    }

    fun executeAutomatically(): LiveData<Boolean> {
        return mExecuteAutomaticallyData
    }

    fun generateNumber(): LiveData<Boolean> {
        return mGenerateNumberData
    }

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
        mScheduleTypeData.postValue(mScheduleType)
    }

    private fun raiseRepeatCount() {
        mRepeatCountData.postValue(mRepeatCount?.toString() ?: "")
    }

    private fun raiseRepeatPeriod() {
        mRepeatPeriodData.postValue(mRepeatPeriod?.toString() ?: "")
    }

    private fun raiseBusinessDaysOnly() {
        mBusinessDaysOnlyData.postValue(mBusinessDaysOnly)
    }

    private fun raiseExecuteAutomatically() {
        mExecuteAutomaticallyData.postValue(mExecuteAutomatically)
    }

    private fun raiseGenerateNumber() {
        mGenerateNumberData.postValue(mGenerateNumber)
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

    private fun getString(resourceId: Int): String {
        val activity = (getApplication<Application>() as App).activity
        return activity?.getString(resourceId) ?: ""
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
