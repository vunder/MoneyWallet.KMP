package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.LocationData
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.convert
import ru.alexeystarchikov.moneywallet.domain.toLocationData
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.encodeTags
import ru.alexeystarchikov.moneywallet.extensions.toLocationData
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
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
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfo
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionImageData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convert
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convertToString
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.retry
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.toId
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.toImageData
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
open class TransactionEditViewModel(
    savedStateHandle: SavedStateHandle,
    database: IMoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    locationObserver: LocationObserver,
    categoryUiModelFactory: CategoryUiModelFactory,
    splitDataModelFactory: SplitDataModelFactory,
    contactsReader: SystemContactsProvider,
    platform: Platform,
    private val receiptInfoServiceFactory: ReceiptInfoServiceFactory,
    private val memoProcessor: MemoProcessor,
    private val fileManager: FileManager,
    crashLogger: CrashLogger
) : TransactionEditViewModelBase(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader,
    platform,
    crashLogger
) {
    private val eventsReceiver = EventsReceiver()

    val noAccounts = database.accountRepo.all.map { it.isEmpty() }

    private val _useLocation = savedStateHandle.getStateFlow("use-location", false)
    private val _canTrackLocation = savedStateHandle.getStateFlow("can-track-location", false)
    private val _locationData =
        savedStateHandle.getStateFlow("location-data", LocationData.NoLocation.convert())
    private val _locationData_typed = _locationData.map { it.toLocationData() }

    private val _images = savedStateHandle.getStateFlow("images", emptyList<String>())

    val images = _images
        .map { list -> list.map { it.toImageData() } }
        .map { list -> list.filter { it !is TransactionImageData.Remove } }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    override fun setId(value: Uuid) {
        savedStateHandle["id"] = Id.TransactionId(value).convert()
    }

    fun editAndExecuteSchedule(id: Uuid) {
        savedStateHandle["id"] = Id.EditAndExecuteScheduleId(id).convert()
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
        _locationData_typed
    ) { editMode, useLocation, canTrack, data ->
        (!editMode && useLocation && canTrack)
                || (editMode && canTrack && (data is LocationData.ManualValue || data is LocationData.Value))
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun getLocationData() = _locationData.value.toLocationData()
    val canSetLocation = combine(
        editMode,
        _canTrackLocation,
        _locationData_typed.map { it is LocationData.NoLocation }.distinctUntilChanged()
    ) { editMode, canTrack, hasNoLocation -> editMode && hasNoLocation && canTrack }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
    val canRemoveLocation = combine(
        editMode,
        _locationData_typed.map { it is LocationData.Value || it is LocationData.ManualValue }
            .distinctUntilChanged()
    ) { editMode, hasLocation -> editMode && hasLocation }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun removeLocation() {
        savedStateHandle["location-data"] = LocationData.Removed.convert()
        changed()
    }

    fun setUseLocation(value: Boolean) {
        savedStateHandle["use-location"] = value
        if (!value)
            savedStateHandle["location-data"] = LocationData.NoLocation.convert()
    }

    fun setCanTrackLocation(value: Boolean) {
        Log.d("TransactionEditViewModel", "setCanTrackLocation $value")
        savedStateHandle["can-track-location"] = value
        if (!value)
            savedStateHandle["location-data"] = LocationData.NoLocation.convert()
    }

    fun setManualLocation(latitude: Double, longitude: Double) {
        savedStateHandle["location-data"] = LocationData.ManualValue(latitude, longitude).convert()
        changed()
    }

    override suspend fun readTransactionData(id: Uuid) {
        super.readTransactionData(id)

        //Images
        val localImages = readImages(id)
        savedStateHandle["images"] =
            localImages.map { it as TransactionImageData.Image }.map {
                TransactionImageData.Add(it.url, it.note).convertToString()
            }
    }

    /**
     * Images
     */
    fun addImage(bytes: ByteArray) {
        Log.d("TransactionEditViewModel", "Adding new image")
        val id = Uuid.new()
        SystemFileSystem.createDirectories(fileManager.getCachePath(""))
        val path = fileManager.getCachePath("img_${id.asString()}")
        SystemFileSystem.sink(path).use { sink ->
            sink.buffered().use { buffered ->
                buffered.write(bytes)
            }
        }
        val image =
            TransactionImageData.Add(url = path.toString(), note = "", id = id).convertToString()
        savedStateHandle["images"] = _images.value + listOf(image)
        changed()
    }

    fun deleteImages(images: List<TransactionImageData>) {
        savedStateHandle["images"] = _images.value
            .map { it.toImageData() }
            .mapNotNull {
                if (!images.contains(it))
                    it
                else when (it) {
                    is TransactionImageData.Remove -> it
                    is TransactionImageData.Image -> {
                        changed()
                        SystemFileSystem.delete(Path(it.url))
                        TransactionImageData.Remove(it.id)
                    }

                    is TransactionImageData.Add -> null
                }
            }
            .map { it.convertToString() }
    }

    private suspend fun saveImages(transactionId: Uuid) {
        _images.value.map { it.toImageData() }.forEach { image ->
            when (image) {
                is TransactionImageData.Add -> {
                    val path = fileManager.getCachePath("img_${image.id.asString()}")
                    SystemFileSystem.source(path).use { source ->
                        source.buffered().use { buffered ->
                            database.transactionDao.add(
                                TransactionImage(
                                    id = image.id,
                                    transactionId = transactionId,
                                    image = buffered.readByteArray(),
                                    note = image.note.ifBlank { null }
                                )
                            )
                        }
                    }
                }

                is TransactionImageData.Remove -> database.transactionDao.removeImage(image.id)
                else -> {}
            }
        }
        if (_images.value.isNotEmpty())
            clearCachedImages()
    }

    /**
     * Save transaction
     */
    open suspend fun save(): Boolean {
        val id = (_id.value.toId() as? Id.TransactionId)?.value ?: emptyGuid()

        database.runInTransaction {
            val oldTransaction = if (id.isNotEmpty() && !_duplicate.value)
                database.transactionDao.get(id)
            else
                null
            val oldTransactionNotification = ModelFactory.toNotification(database, oldTransaction)
            if (_autoCorrectAmount) {
                checkAutoCorrectAmount()
            }
            val transactionId = saveTransaction(id)
            saveSplits(transactionId)
            val transaction = database.transactionDao.get(transactionId)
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

            if (_id.value.toId() is Id.EditAndExecuteScheduleId) {
                val scheduleId = (_id.value.toId() as Id.EditAndExecuteScheduleId).value
                val scheduledTransaction =
                    database.scheduledTransactionDao.get(scheduleId) ?: return@runInTransaction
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
                        database.transactionDao.get(transaction.otherTransactionId!!)
                            ?.let { otherTransaction ->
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
                    otherExecuted = transaction?.otherTransactionId?.let {
                        database.transactionDao.get(
                            it
                        )
                    }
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
            savedStateHandle["other-amount"] = destAmount.convertToString()
            val saveResult = save()
            withContext(Dispatchers.Main) {
                onSave(saveResult)
            }
        }

    private suspend fun saveTransaction(id: Uuid): Uuid {
        //updating balance
        if (editMode.value) {// && !mEditAndExecute) {
            val oldTransaction = database.transactionDao.get(id)
            if (oldTransaction?.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                val oldOtherTransaction =
                    database.transactionDao.get(oldTransaction.otherTransactionId!!)
                if (oldOtherTransaction != null) {
                    if (otherAccountId == null) {
                        //removing transaction when changing transfer to transaction
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction

                        database.runInTransaction {
                            if (oldOtherTransaction.otherTransactionId != null) {
                                val otherTransaction =
                                    database.transactionDao.get(oldOtherTransaction.otherTransactionId!!)
                                otherTransaction?.let { database.transactionDao.remove(it) }
                            }
                            database.transactionDao.remove(oldOtherTransaction)
                        }

                        oldTransaction.otherTransactionId = null
                        database.transactionDao.update(oldTransaction)
                    }
                }
            }
        }
        var otherTransaction: Transaction? = null
        if (otherAccountId != null) {
            otherTransaction =
                if (editMode.value)
                    database.transactionDao.getOther(id) ?: Transaction()
                else
                    Transaction()
            otherTransaction.receiverId = this@TransactionEditViewModel.receiverId
            otherTransaction.date = date.value.value
            otherTransaction.accountId = otherAccountId!!
            if (isCurrencyTransfer) {
                val otherAmount = (_otherAmount.value?.convertToBigDecimal() ?: amount).abs()
                    .multiply(BigDecimal.fromInt(amount.negate().signum()))
                otherTransaction.amount = otherAmount
            } else {
                otherTransaction.amount = amount.negate()
            }
            otherTransaction.categoryId = null
            otherTransaction.projectId = this@TransactionEditViewModel.projectId
            otherTransaction.isConfirmed = _confirmed.value
            otherTransaction.memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
            otherTransaction.contact = contactText.value.ifBlank { null }
        }
        //Saving transaction
        val transaction = if (editMode.value)
            database.transactionDao.get(id)
        else
            Transaction()

        transaction!!.apply {
            date = this@TransactionEditViewModel.date.value.value
            receiverId = this@TransactionEditViewModel.receiverId
            amount = this@TransactionEditViewModel.amount
            accountId = this@TransactionEditViewModel.accountId
            categoryId = this@TransactionEditViewModel.categoryId
            projectId = this@TransactionEditViewModel.projectId
            isConfirmed = _confirmed.value
            number = numberText.value.ifBlank { null }
            memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
            contact = contactText.value.ifBlank { null }
        }
        if (transaction.id.isNotEmpty()) {
            database.transactionDao.update(transaction)
        } else {
            database.transactionDao.add(transaction.apply { this.id = Uuid.new() })
        }
        database.accountDao.updateAccountBalance(transaction.accountId)
        processTransactionTags(transaction.id)
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.id.isNotEmpty()) {
                database.transactionDao.update(otherTransaction)
            } else {
                //Created new other transaction, making link
                otherTransaction.otherTransactionId = transaction.id
                database.transactionDao.add(otherTransaction.apply {
                    this.id = Uuid.new()
                })
                transaction.otherTransactionId = otherTransaction.id
                database.transactionDao.update(transaction)
            }
            database.accountDao.updateAccountBalance(otherTransaction.accountId)
            processTransactionTags(otherTransaction.id)
        } else if (editMode.value) {
            transaction.otherTransactionId = null
            database.transactionDao.update(transaction)
        }
//        GlobalBus.post(UpdateAllWidgetsNotification())
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
        if (otherTransaction != null) {
            GlobalBus.post(DataChangeNotification("Transaction", otherTransaction))
        }
        return transaction.id
    }

    private suspend fun processTransactionTags(transactionId: Uuid) {
        val tagsToSave: Set<String> = HashSet(getTags())
        val currentTags = database.tagDao.getTags(transactionId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.tagDao.removeTag(transactionId, tag)
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTagsFlow.first()
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.addTag(Tag(id = Uuid.new(), name = tag))
                database.tagDao.addTransactionTag(Uuid.new(), transactionId, tag)
            }
        }
    }

    private suspend fun saveSplits(transactionId: Uuid) {
        val dao = database.transactionDao
        for (split in _splits.value) {
            val entity = when (split.state) {
                SplitState.Add -> {
                    Split(
                        id = Uuid.new(),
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

    private suspend fun saveLocation(transactionId: Uuid) {
        val oldLocation = database.transactionDao.getLocation(transactionId)
            ?: TransactionLocation(transactionId = transactionId)
        when (val locationData = _locationData.value.toLocationData()) {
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
                    database.transactionDao.add(oldLocation.apply {
                        this.id = Uuid.new()
                    })
                else
                    database.transactionDao.update(oldLocation)
            }
        }
    }

    private suspend fun readImages(transactionId: Uuid): List<TransactionImageData> {
        clearCachedImages()

        val data = database.transactionDao.getImages(transactionId)
        return data.map { image ->
            val path = fileManager.getCachePath("img_${image.id.asString()}")
            SystemFileSystem.sink(path).use { sink ->
                sink.buffered().use { buffered ->
                    buffered.write(image.image!!)
                }
            }
            TransactionImageData.Image(
                id = image.id,
                url = path.toString(),
                note = image.note ?: ""
            )
        }
    }

    private fun clearCachedImages() {
        val cache = fileManager.getCachePath("", ensureExists = true)
        val files = fileManager.listFiles(cache.toString())
        for (file in files.filter { it.startsWith("img_") }) {
            try {
                SystemFileSystem.delete(Path(cache, file))
            } catch (ex: Throwable) {
                Log.e(
                    "TransactionEditViewModel.clearCachedImages",
                    "Not able to delete file $file",
                    ex
                )
            }
        }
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
            delay(300.milliseconds) // need delay otherwise "default" amount can overwrite this value
            val sign = if (receipt.type == 1) -1 else 1
            val amount = BigDecimal.fromDouble(receipt.amount * sign)
            savedStateHandle["date"] = receipt.date.toString()
            savedStateHandle["amount"] = amount.convertToString()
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
                amount = BigDecimal.fromDouble(item.sum),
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
            savedStateHandle["account"] = (
                    transaction?.accountId
                        ?: appPreferenceAccessor.lastUsedAccountIdFlow.first().ifNullOrEmpty {
                            database.accountDao.firstOpenId() ?: database.accountDao.firstId()
                        } ?: emptyGuid()
                    ).asString()
        }

        savedStateHandle["use-location"] =
            transactionPreferenceAccessor.useLocationByDefaultFlow.first()

        if (transaction != null) {
            savedStateHandle["amount"] =
                (transaction?.amount ?: BigDecimal.zero()).convertToString()
            if (transaction?.otherTransactionId != null) {
                database.transactionDao.get(transaction.otherTransactionId!!)?.let {
                    savedStateHandle["other-amount"] = it.amount.convertToString()
                }
            }
            savedStateHandle["category"] = transaction?.categoryId?.asString()
            savedStateHandle["other-account"] = transaction?.otherTransactionId?.let {
                database.transactionDao.get(it)?.accountId
            }?.asString()
            savedStateHandle["receiver"] = transaction?.receiverId?.asString()
            savedStateHandle["project"] = transaction?.projectId?.asString()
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
                _splits.update {
                    splits.map {
                        splitDataModelFactory.from(
                            it,
                            currency,
                            transactionPreferenceAccessor.preserveDecimalsFlow.first(),
                            if (duplicate) SplitState.Add else SplitState.NoChanges
                        )
                    }
                }
                if (splits.isNotEmpty()) {
                    savedStateHandle["project"] = null
                    savedStateHandle["category"] = null
                }
                savedStateHandle["tags"] = database.tagDao.getTags(transaction.id).encodeTags()
                if (!duplicate) {
                    savedStateHandle["location-data"] =
                        (database.transactionDao.getLocation(transaction.id)
                            ?.let { it.toLocationData() }
                            ?: LocationData.NoLocation).convert()

                    savedStateHandle["images"] =
                        readImages(transaction.id).map { it.convertToString() }
                }
            } else {
                savedStateHandle["tags"] = ""
                savedStateHandle["images"] = emptyList<String>()
            }
        } else {
            if (transactionPreferenceAccessor.generateTransactionNumberFlow.first())
                savedStateHandle["number"] = getNextNumber(accountId)
//            savedStateHandle["tags"] = emptyList<String>()
//            savedStateHandle["images"] = emptyList<String>()
        }
    }

    init {
        viewModelScope.launch {
            combine(
                _id_typed.filterIsInstance<Id.TransactionId>(),
                _duplicate
            ) { id, duplicate ->
                Pair(id.value, duplicate)
            }.collect { (id, duplicate) ->
                val transaction = if (id.isNotEmpty()) database.transactionDao.get(id) else null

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
            _id_typed
                .filterIsInstance<Id.EditAndExecuteScheduleId>()
                .map { it.value }
                .collect { id ->
                    val scheduledTransaction = database.scheduledTransactionDao.get(id)!!

//                    discardChanges()
                    savedStateHandle["date"] = currentLocalDateTime().toString()

                    fillFieldsFromTransaction(
                        Transaction(
                            receiverId = scheduledTransaction.receiverId,
                            accountId = scheduledTransaction.accountId,
                            amount = scheduledTransaction.amount,
                            categoryId = scheduledTransaction.categoryId,
                            projectId = scheduledTransaction.projectId,
                            isConfirmed = scheduledTransaction.isConfirmed,
                            memo = memoProcessor.processTemplates(
                                scheduledTransaction.memo,
                                scheduledTransaction.nextPayDate
                            ),
                            number = if (scheduledTransaction.isGenerateNumber)
                                getNextNumber(scheduledTransaction.accountId)
                            else
                                scheduledTransaction.number,
                            contact = scheduledTransaction.contact
                        ),
                        false
                    )
                    savedStateHandle["tags"] = database.tagDao.getScheduledTags(id).encodeTags()

                    if (scheduledTransaction.otherTransactionId != null) {
                        database.scheduledTransactionDao.getOther(id)?.let { other ->
                            savedStateHandle["other-account"] = other.accountId.asString()
                            savedStateHandle["other-amount"] = other.amount.convertToString()
                        }
                    }

                    val splits = database.scheduledTransactionDao.getSplits(id)
                    val currency =
                        database.currencyDao.getForAccount(scheduledTransaction.accountId)
                            ?: Currency.UNKNOWN
                    _splits.update {
                        splits.map {
                            splitDataModelFactory.from(
                                it.apply {
                                    memo = memoProcessor.processTemplates(
                                        memo,
                                        scheduledTransaction.nextPayDate
                                    )
                                },
                                currency,
                                transactionPreferenceAccessor.preserveDecimalsFlow.first(),
                                SplitState.Add
                            )
                        }
                    }
                    if (splits.isNotEmpty()) {
                        savedStateHandle["project"] = null
                        savedStateHandle["category"] = null
                    }
                    savedStateHandle["tags"] = database.tagDao.getScheduledTags(id).encodeTags()
                }
        }

        viewModelScope.launch {
            combine(
                editMode,
                _duplicate,
                _locationData_typed.map { it is LocationData.Removed }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
            ) { editMode, duplicate, removed -> (!editMode || duplicate) && !removed }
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
                .combine(_locationData_typed.map { it is LocationData.ManualValue }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
                ) { autoCollect, isManual -> autoCollect && !isManual }
                .combine(_canTrackLocation) { autoCollectAndNotManual, canTrack -> autoCollectAndNotManual && canTrack }
                .flatMapLatest {
                    if (it) locationObserver.locations else flowOf(null)
                }
                .filterNotNull()
                .collect {
                    savedStateHandle["location-data"] = LocationData.from(it).convert()
                }
        }

        eventsReceiver.subscribe<ReceiptInfo.Success> {
            GlobalBus.dropEvent(it::class)
            handleReceiptInfo(it)
        }
    }
}
