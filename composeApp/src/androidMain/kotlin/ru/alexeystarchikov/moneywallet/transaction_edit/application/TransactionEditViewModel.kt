package ru.alexeystarchikov.moneywallet.transaction_edit.application

import android.util.Log
import androidx.core.database.getStringOrNull
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.ifNullOrEmpty
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.services.notifications.models.UpdateAllWidgetsNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionImageData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.retry
import java.math.BigDecimal
import kotlin.math.min
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
open class TransactionEditViewModel(
    savedStateHandle: SavedStateHandle,
    database: MoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    locationObserver: LocationObserver,
    categoryUiModelFactory: CategoryUiModelFactory,
    splitDataModelFactory: SplitDataModelFactory,
    contactsReader: SystemContactsProvider,
    private val receiptInfoServiceFactory: ReceiptInfoServiceFactory,
    private val memoProcessor: MemoProcessor
) : TransactionEditViewModelBase(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader
) {
    private val eventsReceiver = EventsReceiver()

    private val _useLocation = savedStateHandle.getStateFlow("use-location", false)
    private val _canTrackLocation = savedStateHandle.getStateFlow("can-track-location", false)
    private val _locationData =
        savedStateHandle.getStateFlow<LocationData>("location-data", LocationData.NoLocation)

    private val _images = savedStateHandle.getStateFlow("images", emptyList<TransactionImageData>())

    val images = _images
        .map { list -> list.filter { it !is TransactionImageData.Remove } }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    override fun setId(value: Uuid) {
        savedStateHandle["id"] = Id.TransactionId(value)
    }

    fun editAndExecuteSchedule(id: Uuid) {
        savedStateHandle["id"] = Id.EditAndExecuteScheduleId(id)
    }

    /**
     * Location
     */
    val useLocationByDefault = transactionPreferenceAccessor.useLocationByDefaultFlow
    val useLocation = _useLocation
    val canChangeUseLocation =
        combine(editMode, _canTrackLocation) { edit, track -> !edit && track }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    /**
     * Wherever can changes location value to a manual from map:
     *   - new transaction with ability to add location data (location permission is explicitly assumed)
     *   - edit transaction with location permission and having some location value
     */
    val canChangeLocation = combine(
        editMode,
        _useLocation,
        _canTrackLocation,
        _locationData
    ) { editMode, useLocation, canTrack, data ->
        (!editMode && useLocation && canTrack)
                || (editMode && canTrack && (data is LocationData.ManualValue || data is LocationData.Value))
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun getLocationData() = _locationData.value
    val canSetLocation = combine(
        editMode,
        _canTrackLocation,
        _locationData.map { it is LocationData.NoLocation }.distinctUntilChanged()
    ) { editMode, canTrack, hasNoLocation -> editMode && hasNoLocation && canTrack }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
    val canRemoveLocation = combine(
        editMode,
        _locationData.map { it is LocationData.Value || it is LocationData.ManualValue }
            .distinctUntilChanged()
    ) { editMode, hasLocation -> editMode && hasLocation }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun removeLocation() {
        savedStateHandle["location-data"] = LocationData.Removed
        changed()
    }

    fun setUseLocation(value: Boolean) {
        savedStateHandle["use-location"] = value
        if (!value)
            savedStateHandle["location-data"] = LocationData.NoLocation
    }

    fun setCanTrackLocation(value: Boolean) {
        Log.d("TransactionEditViewModel1", "setCanTrackLocation $value")
        savedStateHandle["can-track-location"] = value
        if (!value)
            savedStateHandle["location-data"] = LocationData.NoLocation
    }

    fun setManualLocation(latitude: Double, longitude: Double) {
        savedStateHandle["location-data"] = LocationData.ManualValue(latitude, longitude)
        changed()
    }

    override fun readTransactionData(id: Uuid) {
        super.readTransactionData(id)

        //Images
        val localImages = readImages(id)
        savedStateHandle["images"] =
            localImages.map { it as TransactionImageData.Image }.map {
                TransactionImageData.Add(it.data, it.note)
            }
    }

    /**
     * Images
     */
    fun addImage(bytes: ByteArray) {
        Log.d("", "Adding new image")
        val image = TransactionImageData.Add(bytes, "")
        savedStateHandle["images"] = _images.value + listOf(image)
        changed()
    }

    fun deleteImages(images: List<TransactionImageData>) {
        savedStateHandle["images"] = _images.value.mapNotNull {
            if (!images.contains(it))
                it
            else when (it) {
                is TransactionImageData.Remove -> it
                is TransactionImageData.Image -> {
                    changed()
                    TransactionImageData.Remove(it.id)
                }

                is TransactionImageData.Add -> null
            }
        }
    }

    private fun saveImages(transactionId: Uuid) {
        _images.value.forEach { image ->
            when (image) {
                is TransactionImageData.Add -> database.transactionDao.add(
                    TransactionImage(
                        transactionId = transactionId,
                        image = image.data,
                        note = image.note.ifBlank { null }
                    )
                )

                is TransactionImageData.Remove -> database.transactionDao.removeImage(image.id)
                else -> {}
            }
        }
    }

    /**
     * Save transaction
     */
    open suspend fun save(): Boolean {
        val id = (_id.value as? Id.TransactionId)?.value ?: emptyGuid()

        database.runInTransaction {
            val oldTransaction = if (id.isNotEmpty() && !_duplicate.value)
                database.transactionDao[id]
            else
                null
            val oldTransactionNotification = ModelFactory.toNotification(database, oldTransaction)
            if (_autoCorrectAmount) {
                checkAutoCorrectAmount()
            }
            val transactionId = saveTransaction(id)
            saveSplits(transactionId)
            val transaction = database.transactionDao[transactionId]
            //updating location
            saveLocation(transactionId)
            if (transaction?.otherTransactionId != null)
                saveLocation(transaction.otherTransactionId!!)

            //Updating images
            saveImages(transactionId)
            if (transaction?.otherTransactionId != null) {
                saveImages(transaction.otherTransactionId!!)
            }
            val newTransactionNotification = ModelFactory.toNotification(database, transaction)
            GlobalBus.post(
                TransactionNotificationPair(
                    oldTransactionNotification,
                    newTransactionNotification
                )
            )

            if (_id.value is Id.EditAndExecuteScheduleId) {
                val scheduleId = (_id.value as Id.EditAndExecuteScheduleId).value
                val scheduledTransaction =
                    database.scheduledTransactionDao[scheduleId] ?: return@runInTransaction
                val otherScheduledTransaction =
                    database.scheduledTransactionDao.getOther(scheduleId)
                // Skipping
                scheduledTransaction.skip(database, otherScheduledTransaction)
                // Updating history
                if (transaction != null) {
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
                        database.transactionDao[transaction.otherTransactionId!!]?.let { otherTransaction ->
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
                val scheduledSplits = database.transactionDao.getSplits(transactionId)
                    .map {
                        ScheduledSplit(
                            amount = it.amount,
                            categoryId = it.categoryId,
                            projectId = it.projectId,
                            memo = it.memo,
                            transactionId = scheduleId
                        )
                    }
                val tags = database.tagDao.getTags(transactionId)
                scheduledTransaction.updateHistory(
                    database,
                    otherScheduledTransaction,
                    scheduledSplits,
                    tags,
                    ScheduleEditHistory.EditAndExecute,
                    increaseTime = false,
                    executed = transaction,
                    otherExecuted = transaction?.otherTransactionId?.let { database.transactionDao[it] }
                )
                if (scheduledTransaction.isNothingToExecute()) {
                    scheduledTransaction.updateHistory(
                        database,
                        otherScheduledTransaction,
                        scheduledSplits,
                        tags,
                        ScheduleEditHistory.NothingToExecute,
                        increaseTime = true,
                        executed = null,
                        otherExecuted = null
                    )
                }
            }
        }

        val changed = this.hasChanges.value
        discardChanges()
        return changed
    }

    fun confirmTransfer(destAmount: BigDecimal, onSave: (changed: Boolean) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            savedStateHandle["other-amount"] = destAmount
            onSave(save())
        }

    private fun saveTransaction(id: Uuid): Uuid {
        //updating balance
        var accountBalance = account.value.balance.value
        var otherAccountBalance = otherAccountId?.let { database.accountDao.getBalance(it) }
        if (editMode.value) {// && !mEditAndExecute) {
            val oldTransaction = database.transactionDao[id]
            if (oldTransaction!!.accountId != accountId) {
                //Changed transaction account
                database.accountDao[oldTransaction.accountId]?.let { oldAccount ->
                    if (oldAccount.balance == null) {
                        oldAccount.balance = database.accountDao.getBalance(oldAccount.id)
                    }
                    oldAccount.balance = oldAccount.balance!!.subtract(oldTransaction.amount)
                    database.accountDao.update(oldAccount)
                }
            } else {
                //The same account
                accountBalance = accountBalance.subtract(oldTransaction.amount)
            }
            if (oldTransaction.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                val oldOtherTransaction =
                    database.transactionDao[oldTransaction.otherTransactionId!!]
                if (oldOtherTransaction != null) {
                    if (oldOtherTransaction.accountId != otherAccountId) {
                        database.accountDao[oldOtherTransaction.accountId]?.let {
                            it.balance = database.accountDao.getBalance(it.id)
                                .subtract(oldOtherTransaction.amount)
                            database.accountDao.update(it)
                        }
                    } else {
                        otherAccountBalance =
                            otherAccountBalance?.subtract(oldOtherTransaction.amount)
                    }
                    if (otherAccountId == null) {
                        //removing transaction when changing transfer to transaction
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction
                        database.transactionDao.removeTransaction(oldOtherTransaction)
                        oldTransaction.otherTransactionId = null
                        database.transactionDao.update(oldTransaction)
                    }
                }
            }
        }
        accountBalance = accountBalance.add(amount)
        database.accountDao.updateBalance(accountId, accountBalance)
        var otherTransaction: Transaction? = null
        if (otherAccountId != null) {
            otherTransaction =
                if (editMode.value)
                    database.transactionDao.getOther(id) ?: Transaction()
                else
                    Transaction()
            otherTransaction.receiverId = _receiverId.value
            otherTransaction.date = date.value.value
            otherTransaction.accountId = otherAccountId!!
            if (isCurrencyTransfer) {
                val otherAmount = (_otherAmount.value ?: amount).abs()
                    .multiply(BigDecimal.valueOf(amount.negate().signum().toLong()))
                otherTransaction.amount = otherAmount
            } else {
                otherTransaction.amount = amount.negate()
            }
            otherTransaction.categoryId = null
            otherTransaction.projectId = _projectId.value
            otherTransaction.isConfirmed = _confirmed.value
            otherTransaction.memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
            otherTransaction.contact = contactText.value.ifBlank { null }
            otherAccountBalance = otherAccountBalance?.add(otherTransaction.amount)
            database.accountDao.updateBalance(otherAccountId!!, otherAccountBalance!!)
        }
        //Saving transaction
        val transaction = if (editMode.value)
            database.transactionDao[id]
        else
            Transaction()

        transaction!!.apply {
            date = this@TransactionEditViewModel.date.value.value
            receiverId = _receiverId.value
            amount = _amount.value
            accountId = this@TransactionEditViewModel.accountId
            categoryId = _categoryId.value
            projectId = _projectId.value
            isConfirmed = _confirmed.value
            number = numberText.value.ifBlank { null }
            memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
            contact = contactText.value.ifBlank { null }
        }
        if (transaction.id.isNotEmpty()) {
            database.transactionDao.update(transaction)
        } else {
            database.transactionDao.add(transaction)
        }
        processTransactionTags(transaction.id)
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.id.isNotEmpty()) {
                database.transactionDao.update(otherTransaction)
            } else {
                //Created new other transaction, making link
                otherTransaction.otherTransactionId = transaction.id
                database.transactionDao.add(otherTransaction)
                transaction.otherTransactionId = otherTransaction.id
                database.transactionDao.update(transaction)
            }
            processTransactionTags(otherTransaction.id)
        } else if (editMode.value) {
            transaction.otherTransactionId = null
            database.transactionDao.update(transaction)
        }
        GlobalBus.post(UpdateAllWidgetsNotification())
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
        if (otherTransaction != null) {
            GlobalBus.post(DataChangeNotification("Transaction", otherTransaction))
        }
        return transaction.id
    }

    private fun processTransactionTags(transactionId: Uuid) {
        val tagsToSave: Set<String> = HashSet(getTags())
        val currentTags = database.tagDao.getTags(transactionId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.tagDao.removeTag(transactionId, tag)
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTags
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.add(Tag(tag))
                database.tagDao.addTag(transactionId, tag)
            }
        }
    }

    private fun saveSplits(transactionId: Uuid) {
        val dao = database.transactionDao
        for (split in _splits.value) {
            val entity = when (split.state) {
                SplitState.Add -> {
                    Split(
                        amount = split.item.amount.value,
                        projectId = split.item.project?.id,
                        categoryId = if (split.item.category !is CategoryUiModel.Empty) split.item.category.id else null,
                        memo = split.item.memo.trim { it <= ' ' }.ifBlank { null },
                        transactionId = transactionId
                    ).apply { dao.add(this) }
                }

                SplitState.Edit ->
                    dao.getSplit(split.item.id)?.let { entity ->
                        entity.amount = split.item.amount.value
                        entity.projectId = split.item.project?.id
                        entity.categoryId = if (split.item.category !is CategoryUiModel.Empty)
                            split.item.category.id
                        else
                            null
                        entity.memo = split.item.memo.trim { it <= ' ' }.ifBlank { null }
                        dao.update(entity)
                        entity
                    }

                SplitState.Delete ->
                    dao.getSplit(split.item.id)?.let { entity ->
                        dao.remove(entity)
                        entity
                    }

                else -> null
            }
            entity?.let { GlobalBus.post(DataChangeNotification("Split", it)) }
        }
    }

    private fun saveLocation(transactionId: Uuid) {
        val oldLocation = database.transactionDao.getLocation(transactionId)
            ?: TransactionLocation(transactionId = transactionId)
        when (val locationData = _locationData.value) {
            is LocationData.Removed,
            is LocationData.NoLocation -> database.transactionDao.removeLocation(
                transactionId
            )

            else -> {
                oldLocation.apply {
                    if (locationData is LocationData.ManualValue) {
                        latitude = locationData.lat
                        longitude = locationData.lon
                        accuracy = .0
                        altitude = null
                        altitudeAccuracy = null
                        locationSource = LocationSourceEnum.Manual
                    } else if (locationData is LocationData.Value) {
                        latitude = locationData.lat
                        longitude = locationData.lon
                        accuracy = locationData.acc
                        altitude = locationData.alt
                        altitudeAccuracy = locationData.altAcc
                        locationSource = LocationSourceEnum.parse(locationData.source)
                    }
                }
                if (oldLocation.id.isEmpty())
                    database.transactionDao.add(oldLocation)
                else
                    database.transactionDao.update(oldLocation)
            }
        }
    }

    private fun readImages(transactionId: Uuid): List<TransactionImageData> {
        val images = ArrayList<TransactionImageData>()
        val cursor = database.query(
            "SELECT TransactionImageID, length(Image), Note FROM TransactionImage WHERE ParentTransactionTransactionID=?",
            arrayOf(transactionId.asString())
        )
        while (cursor.moveToNext()) {
            val id = cursor.getUUID(0)!!
            val image = TransactionImageData.Image(
                id = id,
                data = readImage(id, cursor.getInt(1)),
                note = cursor.getStringOrNull(2) ?: ""
            )
            images.add(image)
        }
        return images
    }

    private fun readImage(imageId: Uuid, size: Int): ByteArray {
        //Reading with 1Mb buffer
        val image = ByteArray(size)
        var start = 0
        while (start < size) {
            val length = min(1024 * 1024, size - start)
            val cursor = database.query(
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

    fun setFieldsOrder(value: List<String>) = viewModelScope.launch(Dispatchers.IO) {
        transactionPreferenceAccessor.setFieldsOrder(value)
    }

    /**
     * Scan receipt
     */
    private val _receiptScanState = MutableStateFlow<ReceiptScanStatus>(ReceiptScanStatus.NOP)
    val receiptScanState = _receiptScanState.asStateFlow()

    suspend fun handleReceiptInfo(receipt: ReceiptInfo) {
        if (receipt is ReceiptInfo.Error) {
            _receiptScanState.emit(ReceiptScanStatus.ReceiptError(receipt))
        } else {
            // Transaction
            delay(300) // need delay otherwise "default" amount can overwrite this value
            val sign = if (receipt.type == 1) -1 else 1
            val amount = BigDecimal.valueOf(receipt.amount * sign)
            savedStateHandle["date"] = receipt.date.toString()
            savedStateHandle["amount"] = amount
            // Splits
            scanSplits(receipt)
        }
    }

    private suspend fun scanSplits(receiptInfo: ReceiptInfo) {
        if (!transactionPreferenceAccessor.fillSplitsFromReceiptFlow.first())
            return
        val login = transactionPreferenceAccessor.fnsLoginFlow.first()
        val password = transactionPreferenceAccessor.fnsPasswordFlow.first()

        if (login.isNullOrEmpty() || password.isNullOrEmpty()) {
            _receiptScanState.emit(ReceiptScanStatus.LoginDataError)
            return
        }

        _receiptScanState.emit(ReceiptScanStatus.GettingSplits)
        val svc = receiptInfoServiceFactory.create()
        val sessionResult = suspend { svc.login(login, password) }.retry(3)
        if (sessionResult is NetworkResult.Error) {
            _receiptScanState.emit(ReceiptScanStatus.SignInError(sessionResult))
            return
        }

        val sessionId = (sessionResult as NetworkResult.Success).data
        val ticketResult =
            suspend { svc.getTicket(sessionId, receiptInfo.qr) }.retry(4)
        if (ticketResult is NetworkResult.Error) {
            _receiptScanState.emit(ReceiptScanStatus.GettingTicketError(ticketResult))
            return
        }
        val ticket = (ticketResult as NetworkResult.Success).data
        if (ticket.isBlank()) {
            _receiptScanState.emit(ReceiptScanStatus.ReceiptNotFoundError)
            return
        }

        val receiptResult =
            suspend { svc.getReceipt(sessionId, ticket) }.retry(4)
        if (receiptResult is NetworkResult.Error) {
            _receiptScanState.emit(ReceiptScanStatus.GettingReceiptError(receiptResult))
            return
        }
        val receipt = (receiptResult as NetworkResult.Success).data
        if (receipt.items.isEmpty()) {// receipt.items == null) {
            _receiptScanState.emit(ReceiptScanStatus.ReceiptNoDataError)
            return
        }

        clearSplits()
        for (item in receiptResult.data.items) {
            editSplit(
                splitId = Uuid.new(),
                categoryId = null,
                projectId = null,
                amount = BigDecimal(item.sum),
                memo = """${item.price} x ${item.quantity}
${item.name}"""
            )
        }
        _receiptScanState.emit(ReceiptScanStatus.None)
    }

    override fun onCleared() {
        super.onCleared()
        eventsReceiver.unsubscribe()
    }

    protected suspend fun fillFieldsFromTransaction(transaction: Transaction?, duplicate: Boolean) {
        if (accountId.isEmpty()) {
            savedStateHandle["account"] = transaction?.accountId
                ?: appPreferenceAccessor.lastUsedAccountIdFlow.first().ifNullOrEmpty {
                    database.accountDao.firstOpenId() ?: database.accountDao.first()?.id
                } ?: emptyGuid()
        }

        savedStateHandle["use-location"] =
            transactionPreferenceAccessor.useLocationByDefaultFlow.first()

        if (transaction != null) {
            savedStateHandle["amount"] = transaction?.amount ?: BigDecimal.ZERO
            if (transaction?.otherTransactionId != null) {
                database.transactionDao[transaction.otherTransactionId!!]?.let {
                    savedStateHandle["other-amount"] = it.amount
                }
            }
            savedStateHandle["category"] = transaction?.categoryId
            savedStateHandle["other-account"] = transaction?.otherTransactionId?.let {
                database.transactionDao[it]?.accountId
            }
            savedStateHandle["receiver"] = transaction?.receiverId
            savedStateHandle["project"] = transaction?.projectId
            savedStateHandle["confirmed"] = (transaction?.isConfirmed ?: false) && !duplicate
            savedStateHandle["memo"] = transaction?.memo?.removeLineBreaks() ?: ""
            savedStateHandle["number"] = if (!duplicate && transaction != null)
                transaction.number ?: ""
            else if (transactionPreferenceAccessor.generateTransactionNumberFlow.first())
                getNextNumber(accountId)
            else
                ""
            savedStateHandle["contact"] = transaction?.contact ?: ""

            if (transaction != null && transaction.id.isNotEmpty()) {
                val splits = database.transactionDao.getSplits(transaction.id)
                val currency = database.currencyDao.getForAccount(transaction.accountId)
                    ?: Currency.UNKNOWN
                currency.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimalsFlow.first())
                _splits.update {
                    splits.map {
                        splitDataModelFactory.from(
                            it,
                            currency,
                            if (duplicate) SplitState.Add else SplitState.NoChanges
                        )
                    }
                }
                if (splits.isNotEmpty()) {
                    savedStateHandle["project"] = null
                    savedStateHandle["category"] = null
                }
                savedStateHandle["tags"] = database.tagDao.getTags(transaction.id)
                if (!duplicate) {
                    savedStateHandle["location-data"] =
                        database.transactionDao.getLocation(transaction.id)
                            ?.let { LocationData.from(it) }
                            ?: LocationData.NoLocation

                    savedStateHandle["images"] = readImages(transaction.id)
                }
            } else {
                savedStateHandle["tags"] = emptyList<String>()
                savedStateHandle["images"] = emptyList<TransactionImageData>()
            }
        } else {
            if (transactionPreferenceAccessor.generateTransactionNumberFlow.first())
                savedStateHandle["number"] = getNextNumber(accountId)
        }
    }

    init {
        viewModelScope.launch {
            combine(
                _id.filter { it is Id.TransactionId },
                _duplicate
            ) { id, duplicate ->
                Pair((id as Id.TransactionId).value, duplicate)
            }.collect { (id, duplicate) ->
                val transaction =
                    if (id.isNotEmpty()) database.transactionDao.getFlow(id).first() else null

//                discardChanges()
                savedStateHandle["date"] = (
                        if (!duplicate)
                            transaction?.date ?: currentLocalDateTime()
                        else
                            currentLocalDateTime()
                        ).toString()

                fillFieldsFromTransaction(transaction, duplicate)
            }
        }

        viewModelScope.launch {
            _id.map { (it as? Id.EditAndExecuteScheduleId)?.value }
                .filterNotNull()
                .collect { id ->
                    val transaction = database.scheduledTransactionDao.getItem(id)!!

//                    discardChanges()
                    savedStateHandle["date"] = currentLocalDateTime().toString()

                    fillFieldsFromTransaction(
                        Transaction(
                            receiverId = transaction.receiverId,
                            accountId = transaction.accountId,
                            amount = transaction.amount,
                            categoryId = transaction.categoryId,
                            projectId = transaction.projectId,
                            isConfirmed = transaction.isConfirmed,
                            memo = memoProcessor.processTemplates(
                                transaction.memo,
                                transaction.nextPayDate
                            ),
                            number = if (transaction.isGenerateNumber)
                                getNextNumber(transaction.accountId)
                            else
                                transaction.number,
                            contact = transaction.contact
                        ),
                        false
                    )

                    if (transaction.otherTransactionId != null) {
                        database.scheduledTransactionDao.getOther(id)?.let { other ->
                            savedStateHandle["other-account"] = other.accountId
                            savedStateHandle["other-amount"] = other.amount
                        }
                    }

                    val splits = database.scheduledTransactionDao.getSplits(id)
                    val currency = database.currencyDao.getForAccount(transaction.accountId)
                        ?: Currency.UNKNOWN
                    currency.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimalsFlow.first())
                    _splits.update {
                        splits.map {
                            splitDataModelFactory.from(
                                it.apply {
                                    memo = memoProcessor.processTemplates(
                                        memo,
                                        transaction.nextPayDate
                                    )
                                },
                                currency,
                                SplitState.Add
                            )
                        }
                    }
                    if (splits.isNotEmpty()) {
                        savedStateHandle["project"] = null
                        savedStateHandle["category"] = null
                    }
                    savedStateHandle["tags"] = database.tagDao.getScheduledTags(id)
                }
        }

        viewModelScope.launch {
            combine(
                editMode,
                _duplicate,
                _locationData.map { it is LocationData.Removed }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
            ) { editMode, duplicate, removed -> (!editMode || duplicate) && !removed }
                .onEach { Log.d("TransactionEditViewModel1", "onEach combine $it") }
                .filter { it }
                .flatMapLatest {
                    combine(
                        editMode,
                        _duplicate,
                        _useLocation
                    ) { p1, p2, p3 ->
                        (!p1 || p2) && p3
                    }
                }
                .combine(_locationData.map { it is LocationData.ManualValue }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
                ) { autoCollect, isManual -> autoCollect && !isManual }
                .combine(_canTrackLocation) { autoCollectAndNotManual, canTrack -> autoCollectAndNotManual && canTrack }
                .flatMapLatest {
                    Log.d("TransactionEditViewModel1", "flatMapLatest $it")
                    if (it) locationObserver.locations else flowOf(null)
                }
                .onEach { Log.d("TransactionEditViewModel1", "onEach location $it") }
                .filterNotNull()
                .collect {
                    Log.d("TransactionEditViewModel1", "provider=${it.provider}")
                    savedStateHandle["location-data"] = LocationData.from(it)
                }
        }

        viewModelScope.launch {
            _locationData.collect { Log.d("TransactionEditViewModel1", "LocationData=$it") }
        }

        eventsReceiver.subscribe<ReceiptInfo.Success> {
            GlobalBus.dropEvent(it.javaClass)
            Log.d("", "Receipt info within TransactionEditViewModel1 $it")
            handleReceiptInfo(it)
        }
    }
}