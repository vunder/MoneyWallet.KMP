package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.util.Log
import androidx.preference.PreferenceManager
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableEmitter
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.core.SingleEmitter
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.schedulers.Schedulers
import io.reactivex.rxjava3.subjects.PublishSubject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.w3c.dom.Node
import ru.alexeystarchikov.moneywallet.cloud.models.LocationModel
import ru.alexeystarchikov.moneywallet.cloud.models.SplitModel
import ru.alexeystarchikov.moneywallet.cloud.models.TransactionModel
import ru.alexeystarchikov.moneywallet.cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.cloud.XmlGeneratorFactory
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataReceivingNotification
import ru.alexeystarchikov.moneywallet.services.notifications.SharedDataSendingNotification
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.*
import java.io.*
import java.math.BigDecimal
import java.nio.charset.StandardCharsets
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.collections.ArrayList

class SharedDataService(private val mApp: App) : OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mWrapper: OneDriveClientWrapper

    @Inject
    lateinit var eventBus: EventBus

    private val mCompositeDisposable = CompositeDisposable()
    private var sendDisposable: Disposable? = null
    private var receiveDisposable: Disposable? = null
    private var mCalendarForSend: Calendar? = null
    private var mCalendarForReceive: Calendar? = null
    private var mSending = false
    private var mReceiving = false
    private val mSubject = PublishSubject.create<Int>()
    private var notification: Disposable
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    init {
        mApp.appComponent.inject(this)
        PreferenceManager.getDefaultSharedPreferences(mApp)
            .registerOnSharedPreferenceChangeListener(this)
        notification = eventBus.queue(EventQueue.TRANSACTION_NOTIFICATION_EVENT)
            .doOnNext(::onTransactionNotification).subscribe()
        mCompositeDisposable.add(Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
            .observeOn(Schedulers.io())
            .delay(1, TimeUnit.MILLISECONDS)
            .subscribe { _: Any? -> querySend() })
        mCompositeDisposable.add(Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
            .observeOn(Schedulers.io())
            .delay(1, TimeUnit.MILLISECONDS)
            .subscribe { _: Any? -> queryReceive() })
        mCompositeDisposable.add(
            mSubject.debounce(1, TimeUnit.SECONDS).subscribe { updateAllWidgets(mApp.activity) })
    }

    fun destroy() {
        notification.dispose()
        if (!mCompositeDisposable.isDisposed) {
            mCompositeDisposable.dispose()
        }
        disposeSend()
        disposeReceive()
        job.cancel()
    }

    fun restart() {
        mCompositeDisposable.clear()
        disposeSend()
        disposeReceive()
        mCompositeDisposable.add(Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
            .observeOn(Schedulers.io())
            .delay(1, TimeUnit.MILLISECONDS)
            .subscribe { _: Any? -> querySend() })
        mCompositeDisposable.add(Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
            .observeOn(Schedulers.io())
            .delay(1, TimeUnit.MILLISECONDS)
            .subscribe { _: Any? -> queryReceive() })
        mCompositeDisposable.add(
            mSubject.debounce(1, TimeUnit.SECONDS).subscribe { updateAllWidgets(mApp.activity) })
    }

    private fun onTransactionNotification(pair: TransactionNotificationPair) {
        if (!OneDriveClientWrapper.isSharedDataEnabled(mApp)
            || (pair.first?.FromSync == true)
            || (pair.second?.FromSync == true)
        )
            return

        val oldTransaction =
            if (pair.first != null) TransactionModel.toTransactionModel(pair.first) else null
        val newTransaction =
            if (pair.second != null) TransactionModel.toTransactionModel(pair.second) else null
        saveToCache(mApp, oldTransaction, newTransaction)
        sendCache()
    }

    private fun disposeSend() {
        mCalendarForSend = null
        if (sendDisposable?.isDisposed == false) sendDisposable?.dispose()
        sendDisposable = null
    }

    private fun disposeReceive() {
        mCalendarForReceive = null
        if (receiveDisposable?.isDisposed == false) receiveDisposable?.dispose()
        receiveDisposable = null
    }

    private fun querySend() {
        if (!OneDriveClientWrapper.isSharedDataEnabled(mApp)) return
        if (mCalendarForSend == null && mWrapper.isRegistered) {
            sendCache()
        } else {
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.SECOND, -30)
            if (mCalendarForSend != null && calendar > mCalendarForSend!! && mWrapper.isRegistered) {
                sendCache()
            } else {
                Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
                    .observeOn(Schedulers.io())
                    .delay(30000, TimeUnit.MILLISECONDS)
                    .doOnSuccess { querySend() }
                    .subscribe()
            }
        }
    }

    private fun queryReceive() {
        if (!OneDriveClientWrapper.isSharedDataEnabled(mApp)) return
        if (mCalendarForReceive == null && mWrapper.isRegistered) {
            receiveCache()
        } else {
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.SECOND, -30)
            if (mCalendarForReceive != null && calendar > mCalendarForReceive!! && mWrapper.isRegistered) {
                receiveCache()
            } else {
                Single.create { s: SingleEmitter<Any?> -> s.onSuccess(0) }
                    .observeOn(Schedulers.io())
                    .delay(30000, TimeUnit.MILLISECONDS)
                    .doOnSuccess { queryReceive() }
                    .subscribe()
            }
        }
    }

    private fun sendCache() {
        if (OneDriveClientWrapper.isSharedDataEnabled(mApp) && mWrapper.isNetworkEnabled && !mSending) {
            val folder = File(mApp.filesDir.path + "/SyncSend")
            if (folder.exists() && !mSending) {
                mSending = true
                folder.listFiles()?.let { files ->
                    disposeSend()
                    sendDisposable = Observable.fromArray(*files)
                        .doOnNext {
                            eventBus.publish(
                                EventQueue.SHARED_DATA_SEND_EVENT,
                                SharedDataSendingNotification(true)
                            )
                        }
                        .concatMap { file: File ->
                            val total = StringBuilder()
                            FileReader(file).use { fr ->
                                BufferedReader(fr).use { br ->
                                    var line: String?
                                    while (br.readLine().also { line = it } != null) {
                                        total.append(line).append('\n')
                                    }
                                }
                            }
                            val text = total.toString()
                            val p1 = text.indexOf("<Dest>")
                            val p2 = text.indexOf("</Dest>")
                            if (p1 < 0 || p2 < 0) {
                                val properties = hashMapOf(
                                    "Source" to "sendCache",
                                    "File" to file.name
                                )
                                CrashesHelper.logError(
                                    java.lang.Exception("Did not find Dest"),
                                    properties,
                                    ErrorAttachmentLog.attachmentWithText(text, file.absolutePath)
                                )
                                return@concatMap Observable.just(file)
                            }
                            val subscriber = text.substring(p1 + 6, p2)
                            Observable.create { o: ObservableEmitter<File> ->
                                mWrapper.sendTransaction(
                                    subscriber,
                                    file.name,
                                    text.toByteArray()
                                )
                                    .doOnEvent {
                                        o.onNext(file)
                                        o.onComplete()
                                    }
                                    .doOnError { error: Throwable? -> o.onError(error!!) }
                                    .subscribe()
                            }
                        }
                        .subscribe(
                            { file: File ->
                                if (!file.delete()) {
                                    mSending = false
                                    throw IOException("Cannot delete file " + file.name)
                                }
                            },
                            { error: Throwable ->
                                CrashesHelper.logError(error, "Send transaction")
                                mCalendarForSend = Calendar.getInstance(Locale.getDefault())
                                eventBus.publish(
                                    EventQueue.SHARED_DATA_SEND_EVENT,
                                    SharedDataSendingNotification(false)
                                )
                                mSending = false
                                querySend()
                            }
                        ) {
                            mCalendarForSend = Calendar.getInstance(Locale.getDefault())
                            eventBus.publish(
                                EventQueue.SHARED_DATA_SEND_EVENT,
                                SharedDataSendingNotification(false)
                            )
                            mSending = false
                            querySend()
                        }
                }
            } else {
                mCalendarForSend = Calendar.getInstance(Locale.getDefault())
                querySend()
            }
        } else {
            mCalendarForSend = Calendar.getInstance(Locale.getDefault())
            querySend()
        }
    }

    private fun receiveCache() {
        if (OneDriveClientWrapper.isSharedDataEnabled(mApp) && mWrapper.isNetworkEnabled && !mReceiving) {
            mReceiving = true
            Log.d(
                OneDriveClientWrapper::class.java.simpleName,
                "Thread " + Thread.currentThread().name + ": receiveCache"
            )
            scope.launch {
                mWrapper.init()
                    .catch {
                        mCalendarForReceive = Calendar.getInstance(Locale.getDefault())
                        mReceiving = false
                        queryReceive()
                    }
                    .collect { initialized ->
                        val deviceName = PreferenceManager.getDefaultSharedPreferences(mApp)
                            .getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
                        if (!deviceName.isNullOrBlank() && initialized) {
                            val folder = File(mApp.filesDir.path + "/SyncReceive")
                            if (!folder.exists()) {
                                if (!folder.mkdir()) {
                                    mReceiving = false
                                    mCalendarForReceive = Calendar.getInstance(Locale.getDefault())
                                    queryReceive()
                                    return@collect
                                }
                            }
                            disposeReceive()
                            receiveDisposable = mWrapper.getTransactions(deviceName)
                                .subscribeOn(Schedulers.io())
                                .observeOn(Schedulers.io())
                                .doOnNext {
                                    eventBus.publish(
                                        EventQueue.SHARED_DATA_RECEIVE_EVENT,
                                        SharedDataReceivingNotification(true)
                                    )
                                }
                                .subscribe(
                                    { bytes: ByteArray ->
                                        receiveTransaction(bytes, object : SharedDataInterface {
                                            override fun onAddTransaction(model: TransactionModel) {
                                                addSyncTransaction(model)
                                            }

                                            override fun onEditTransaction(
                                                oldModel: TransactionModel,
                                                newModel: TransactionModel
                                            ) {
                                                editSyncTransaction(oldModel, newModel)
                                            }

                                            override fun onRemoveTransaction(model: TransactionModel) {
                                                removeSyncTransaction(model)
                                            }
                                        })
                                    },
                                    {
                                        mCalendarForReceive =
                                            Calendar.getInstance(Locale.getDefault())
                                        eventBus.publish(
                                            EventQueue.SHARED_DATA_RECEIVE_EVENT,
                                            SharedDataReceivingNotification(false)
                                        )
                                        mReceiving = false
                                        queryReceive()
                                    }
                                ) {
                                    mCalendarForReceive = Calendar.getInstance(Locale.getDefault())
                                    eventBus.publish(
                                        EventQueue.SHARED_DATA_RECEIVE_EVENT,
                                        SharedDataReceivingNotification(false)
                                    )
                                    mReceiving = false
                                    queryReceive()
                                }
                        } else {
                            mCalendarForReceive = Calendar.getInstance(Locale.getDefault())
                            mReceiving = false
                            queryReceive()
                        }
                    }
            }
        } else {
            mCalendarForReceive = Calendar.getInstance(Locale.getDefault())
            queryReceive()
        }
    }

    //TODO: Save items in receive and then process them
//    private void saveItem(byte[] bytes, File folder) {
//        long time = Calendar.getInstance(Locale.getDefault()).getTime().getTime();
//        File file = new File(folder, time + ".xml");
//        try {
//            if (file.createNewFile()) {
//                FileOutputStream stream = new FileOutputStream(file);
//                stream.write(bytes);
//                stream.flush();
//                stream.close();
//            }
//        } catch (IOException e) {
//            CrashesHelper.logError(e, "TransactionsSynchronizationService.saveItem");
//        }
//    }

    //TODO: Save items in receive and then process them
    //    private void saveItem(byte[] bytes, File folder) {
    //        long time = Calendar.getInstance(Locale.getDefault()).getTime().getTime();
    //        File file = new File(folder, time + ".xml");
    //        try {
    //            if (file.createNewFile()) {
    //                FileOutputStream stream = new FileOutputStream(file);
    //                stream.write(bytes);
    //                stream.flush();
    //                stream.close();
    //            }
    //        } catch (IOException e) {
    //            CrashesHelper.logError(e, "TransactionsSynchronizationService.saveItem");
    //        }
    //    }

    interface SharedDataInterface {
        fun onAddTransaction(model: TransactionModel)
        fun onEditTransaction(oldModel: TransactionModel, newModel: TransactionModel)
        fun onRemoveTransaction(model: TransactionModel)
    }

    private fun receiveTransaction(data: ByteArray, sync: SharedDataInterface) {
        val factory = DocumentBuilderFactory.newInstance()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(ByteArrayInputStream(data))
            val root = dom.documentElement
            var operation = ""
            var sender = ""
            var dest = ""
            var sourceTransactionNode: Node? = null
            val nodes = root.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                when (node.nodeName) {
                    "Operation" -> operation = node.textContent
                    "Sender" -> sender = node.textContent
                    "Dest" -> dest = node.textContent
                    "SourceTransaction" -> sourceTransactionNode = node
                }
            }
            val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(mApp)
            if (dest == sharedPreferences.getString(
                    PreferencesHelper.SHARED_DATA_DEVICE_NAME,
                    ""
                ) && getSubscribers(sharedPreferences).contains(sender)
            ) {
                val newModel = parseModel(root)
                when (operation) {
                    "Add" -> sync.onAddTransaction(newModel)
                    "Edit" -> {
                        val oldModel = parseModel(sourceTransactionNode)
                        sync.onEditTransaction(oldModel, newModel)
                    }
                    "Delete" -> sync.onRemoveTransaction(newModel)
                }
            }
        } catch (e: java.lang.Exception) {
            val properties = hashMapOf(
                "Source" to "receiveTransaction"
            )
            CrashesHelper.logError(
                e,
                properties,
                ErrorAttachmentLog.attachmentWithText(
                    String(data, StandardCharsets.UTF_8),
                    "data.xml"
                )
            )
        }
    }

    private fun parseModel(elementNode: Node?): TransactionModel {
        val model = TransactionModel()
        parseModelBody(model, elementNode)
        val nodes = elementNode!!.childNodes
        for (i in 0 until nodes.length) {
            if (nodes.item(i).nodeName == "OtherTransaction") {
                model.OtherTransaction = TransactionModel()
                parseModelBody(model.OtherTransaction, nodes.item(i))
            }
        }
        return model
    }

    private fun parseModelBody(model: TransactionModel?, elementNode: Node?) {
        val nodes = elementNode!!.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            when (node.nodeName) {
                "ID" -> model!!.ID = node.textContent
                "Account" -> model!!.Account = node.textContent
                "Date" -> model!!.Date = node.textContent
                "Receiver" -> model!!.Receiver = node.textContent
                "Amount" -> model!!.Amount = node.textContent
                "Category" -> model!!.Category = node.textContent
                "Project" -> model!!.Project = node.textContent
                "Memo" -> model!!.Memo = node.textContent
                "Number" -> model!!.Number = node.textContent
                "IsConfirmed" -> model!!.IsConfirmed = node.textContent == "true"
                "Contact" -> model!!.Contact = node.textContent
                "Splits" -> {
                    val splitNodes = node.childNodes
                    model!!.Splits = ArrayList()
                    var j = 0
                    while (j < splitNodes.length) {
                        if (splitNodes.item(j).nodeName == "Split") {
                            model.Splits?.add(parseSplitModel(splitNodes.item(j)))
                        }
                        ++j
                    }
                }
                "Tags" -> model!!.Tags = parseTags(node)
                "Position" -> model!!.Position = parseLocationModel(node)
            }
        }
    }

    private fun parseSplitModel(elementNode: Node): SplitModel {
        val model = SplitModel()
        val nodes = elementNode.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            when (node.nodeName) {
                "ID" -> model.ID = node.textContent
                "Amount" -> model.Amount = node.textContent
                "Category" -> model.Category = node.textContent
                "Project" -> model.Project = node.textContent
                "Memo" -> model.Memo = node.textContent
            }
        }
        return model
    }

    private fun updateAccount(dao: AccountDao, accountIds: List<Int>) {
        for (id in accountIds) {
            val account = dao[id]
            account?.balance = dao.getBalance(id)
            dao.update(account!!)
        }
    }

    private fun findTransaction(db: MoneyWalletDatabase, model: TransactionModel?): Transaction? {
        return db.transactionDao.find(
            model!!.Date, model.Amount!!.toDouble(),
            model.Account,
            model.Receiver,
            model.Category,
            model.Project
        )
    }

    private fun addSyncTransaction(model: TransactionModel) {
        val transaction = TransactionModel.toTransaction(model, mDatabase) ?: return
        transaction.id = mDatabase.transactionDao.add(transaction)
        if (model.Position != null) {
            val location = LocationModel.toTransactionLocation(model.Position!!)
            location.transactionId = transaction.id
            location.syncId = UUID.randomUUID()
            mDatabase.transactionDao.add(location)
        }
        val accountToUpdate: MutableList<Int> = ArrayList()
        accountToUpdate.add(transaction.accountId)
        if (model.OtherTransaction != null) {
            val otherTransaction =
                TransactionModel.toTransaction(model.OtherTransaction!!, mDatabase)
            if (otherTransaction != null) {
                otherTransaction.otherTransactionId = transaction.id
                otherTransaction.id = mDatabase.transactionDao.add(otherTransaction)
                transaction.otherTransactionId = otherTransaction.id
                mDatabase.transactionDao.update(transaction)
                if (model.OtherTransaction!!.Position != null) {
                    val location =
                        LocationModel.toTransactionLocation(model.OtherTransaction!!.Position!!)
                    location.transactionId = otherTransaction.id
                    location.syncId = UUID.randomUUID()
                    mDatabase.transactionDao.add(location)
                }
                accountToUpdate.add(otherTransaction.accountId)
            }
        }
        if (model.Splits != null && model.Splits!!.size > 0) {
            for (splitModel in model.Splits!!) {
                val split = SplitModel.toSplit(splitModel, mDatabase)
                split.transactionId = transaction.id
                mDatabase.transactionDao.add(split)
            }
        }
        if (model.Tags != null) {
            //Adding new tags
            val allTags = mDatabase.tagDao.allTags
            for (tag in model.Tags!!) {
                if (!allTags.contains(tag)) mDatabase.tagDao.insert(Tag(tag))
                mDatabase.tagDao.addTag(transaction.id, tag)
            }
        }
        if (model.OtherTransaction != null && model.OtherTransaction!!.Tags != null) {
            //Adding new tags
            val allTags = mDatabase.tagDao.allTags
            for (tag in model.Tags!!) {
                if (!allTags.contains(tag)) mDatabase.tagDao.insert(Tag(tag))
                mDatabase.tagDao.addTag(transaction.otherTransactionId!!, tag)
            }
        }
        updateAccount(mDatabase.accountDao, accountToUpdate)
        val transactionNotification = ModelFactory.toNotification(mDatabase, transaction)
        eventBus.publish(
            EventQueue.TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(null, transactionNotification, true)
        )
        mSubject.onNext(0)
    }

    private fun editSyncTransaction(oldModel: TransactionModel, newModel: TransactionModel) {
        if (mDatabase.accountDao.find(oldModel.Account) == null || mDatabase.accountDao.find(
                newModel.Account
            ) == null
        ) return
        val accountToUpdate: MutableList<Int> = ArrayList()
        val oldTransaction = mDatabase.transactionDao.find(
            oldModel.Date, oldModel.Amount!!.toDouble(),
            oldModel.Account,
            oldModel.Receiver,
            oldModel.Category,
            oldModel.Project
        )
            ?: return
        val oldTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction)
        accountToUpdate.add(oldTransaction.accountId)
        oldTransaction.date = DateTypeConverter.toDate(newModel.Date)
        oldTransaction.accountId = mDatabase.accountDao.find(newModel.Account)?.id ?: 0
        if (!newModel.Receiver.isNullOrBlank()) {
            var receiver = mDatabase.receiverDao.findExact(newModel.Receiver)
            if (receiver == null) {
                receiver = Receiver()
                receiver.name = newModel.Receiver!!
                receiver.id = mDatabase.receiverDao.add(receiver)
            }
            oldTransaction.receiverId = receiver.id
        } else {
            oldTransaction.receiverId = null
        }
        oldTransaction.amount = BigDecimal.valueOf(newModel.Amount!!.toDouble())
        accountToUpdate.add(oldTransaction.accountId)
        oldTransaction.memo = newModel.Memo
        oldTransaction.number = newModel.Number
        oldTransaction.isConfirmed = newModel.IsConfirmed
        oldTransaction.contact = newModel.Contact
        if (!newModel.Project.isNullOrBlank()) {
            var project: Project?
            val parts = newModel.Project!!.split(":").toTypedArray()
            project = mDatabase.projectDao.findFullname(newModel.Project!!)
            if (project == null) {
                if (parts.size == 1) {
                    project = Project(parts[0], null)
                    project.id = mDatabase.projectDao.add(project)
                } else {
                    var parentId: Int? = null
                    for (i in parts.indices) {
                        project = if (parentId != null) mDatabase.projectDao.find(
                            parts[i],
                            parentId
                        ) else mDatabase.projectDao.find(parts[i])
                        if (project == null) {
                            project = Project(parts[i], null)
                            project.parentId = parentId
                            project.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                            parentId = mDatabase.projectDao.add(project)
                        } else {
                            parentId = project.id
                        }
                    }
                }
            }
            if (project != null) oldTransaction.projectId = project.id
        } else {
            oldTransaction.projectId = null
        }
        if (!newModel.Category.isNullOrBlank()) {
            val parts = newModel.Category!!.split(":").toTypedArray()
            var parentId: Int? = null
            var category: Category?
            for (i in parts.indices) {
                category = if (parentId != null) mDatabase.categoryDao.find(
                    parts[i],
                    parentId
                ) else mDatabase.categoryDao.find(parts[i])
                if (category == null) {
                    category = Category(parts[i], oldTransaction.amount > BigDecimal.ZERO)
                    category.parentId = parentId
                    val name = java.lang.StringBuilder(parts[0])
                    for (j in 1 until i) {
                        name.append(":").append(parts[j])
                    }
                    if (i > 0) {
                        name.append(":").append(parts[i])
                    }
                    category.fullName = name.toString()
                    parentId = mDatabase.categoryDao.add(category)
                } else {
                    parentId = category.id
                }
            }
            oldTransaction.categoryId = parentId
        } else {
            oldTransaction.categoryId = null
        }
        val otherTransaction = if (newModel.OtherTransaction != null)
            TransactionModel.toTransaction(newModel.OtherTransaction!!, mDatabase)
        else
            null
        if (newModel.OtherTransaction != null) {
            //process transfer
            //val otherTransaction = TransactionModel.toTransaction(newModel.OtherTransaction!!, mDatabase)
            if (otherTransaction != null) {
                accountToUpdate.add(otherTransaction.accountId)
                if (oldModel.OtherTransaction == null) {
                    //Create transfer
                    mDatabase.transactionDao.removeSplits(oldTransaction.id)
                    otherTransaction.otherTransactionId = oldTransaction.id
                    val id = mDatabase.transactionDao.add(otherTransaction)
                    otherTransaction.id = id
                    oldTransaction.otherTransactionId = id
                } else {
                    val oldOtherTransaction = findTransaction(mDatabase, oldModel.OtherTransaction)
                    if (oldOtherTransaction != null) {
                        accountToUpdate.add(oldOtherTransaction.accountId)
                        otherTransaction.id = oldOtherTransaction.id
                        otherTransaction.otherTransactionId = oldOtherTransaction.otherTransactionId
                    }
                    mDatabase.transactionDao.update(otherTransaction)
                }
            }
        } else if (oldModel.OtherTransaction != null && oldTransaction.otherTransactionId != null) {
            //Have to remove paired transaction from transfer
            val oldOtherTransaction = mDatabase.transactionDao[oldTransaction.otherTransactionId!!]
            accountToUpdate.add(oldOtherTransaction!!.accountId)
            mDatabase.transactionDao.removeLocation(oldTransaction.otherTransactionId!!)
            mDatabase.transactionDao.removeSplits(oldTransaction.otherTransactionId!!)
            mDatabase.transactionDao.removeTransaction(oldTransaction.otherTransactionId!!)
            oldTransaction.otherTransactionId = null
        }
        mDatabase.transactionDao.update(oldTransaction)
        //Splits
        if (oldModel.Splits != null || newModel.Splits != null) {
            var syncStateConsistency = true
            val resolvedSplits: MutableList<Split> = ArrayList()
            val presentSplits = mDatabase.transactionDao.getSplits(oldTransaction.id)
            val oldSplits: MutableList<Split> = ArrayList()
            if (oldModel.Splits != null) {
                for (splitModel in oldModel.Splits!!) {
                    oldSplits.add(SplitModel.toSplit(splitModel, mDatabase))
                }
                //Splits in DB should 100% match to "old sync model"
                for (syncSplit in oldSplits) {
                    for (dbSplit in presentSplits) {
                        if (syncSplit.amount.compareTo(dbSplit.amount) == 0 &&
                            syncSplit.categoryId == dbSplit.categoryId &&
                            syncSplit.projectId == dbSplit.projectId &&
                            syncSplit.memo == dbSplit.memo
                        ) {
                            resolvedSplits.add(syncSplit)
                            break
                        }
                    }
                }
                if (resolvedSplits.size != presentSplits.size) {
                    //Current DB state is not matching to old sync state
                    //Removing all current splits
                    mDatabase.transactionDao.removeSplits(oldTransaction.id)
                    syncStateConsistency = false
                }
            }
            val newSplits: MutableList<Split> = ArrayList()
            if (newModel.Splits != null) {
                for (splitModel in newModel.Splits!!) {
                    newSplits.add(SplitModel.toSplit(splitModel, mDatabase))
                }
                if (resolvedSplits.size != presentSplits.size) {
                    //Current DB state is not matching to old sync state
                    //Adding new splits
                    for (split in newSplits) {
                        split.transactionId = oldTransaction.id
                        split.id = 0
                        mDatabase.transactionDao.add(split)
                    }
                    syncStateConsistency = false
                }
            }
            if (syncStateConsistency) {
                //Current DB state is matching to old sync state
                var i = 0
                //Removed/Edited splits
                while (i < oldSplits.size) {
                    var split: Split? = null
                    for (j in newSplits.indices) {
                        if (newSplits[j].id == oldSplits[i].id) {
                            split = newSplits[j]
                            break
                        }
                    }
                    var currentSplit: Split? = null
                    for (j in presentSplits.indices) {
                        val ps = presentSplits[j]
                        if (ps.amount.compareTo(oldSplits[i].amount) == 0 &&
                            ps.categoryId == oldSplits[i].categoryId &&
                            ps.projectId == oldSplits[i].projectId &&
                            ps.memo == oldSplits[i].memo
                        ) {
                            currentSplit = ps
                            break
                        }
                    }
                    if (split == null) {
                        //Removed split
                        if (currentSplit != null) {
                            mDatabase.transactionDao.remove(currentSplit)
                            presentSplits.remove(currentSplit)
                            oldSplits.removeAt(i)
                        } else {
                            ++i
                        }
                    } else if (currentSplit != null) {
                        //Edited split
                        currentSplit.amount = split.amount
                        currentSplit.categoryId = split.categoryId
                        currentSplit.projectId = split.projectId
                        currentSplit.memo = split.memo
                        mDatabase.transactionDao.update(currentSplit)
                        oldSplits.removeAt(i)
                        for (j in newSplits.indices) {
                            if (newSplits[j].id == split.id) {
                                //When editing splits old and new sync id are the same
                                newSplits.removeAt(j)
                                break
                            }
                        }
                    } else {
                        ++i
                    }
                }
                //All rest items are new splits
                //Added new splits
                for (split in newSplits) {
                    split.transactionId = oldTransaction.id
                    split.id = 0
                    mDatabase.transactionDao.add(split)
                }
            }
        }
        //Location
        val oldLocation = mDatabase.transactionDao.getLocation(oldTransaction.id)
        var newLocation: TransactionLocation? = null
        if (newModel.Position != null) {
            newLocation = LocationModel.toTransactionLocation(newModel.Position!!)
        }
        if (oldLocation != null) {
            //There was location
            if (newLocation == null) {
                //Removing location
                mDatabase.transactionDao.remove(oldLocation)
            } else {
                //Updating location
                oldLocation.assignData(newLocation)
                mDatabase.transactionDao.update(oldLocation)
                if (otherTransaction != null) {
                    val oldOtherLocation = mDatabase.transactionDao.getLocation(otherTransaction.id)
                        ?: TransactionLocation()
                    oldOtherLocation.assignData(newLocation)
                    oldOtherLocation.transactionId = otherTransaction.id
                    if (oldOtherLocation.syncId == SyncModel.EMPTY)
                        oldOtherLocation.syncId = UUID.randomUUID()
                    if (oldOtherLocation.id == 0)
                        mDatabase.transactionDao.add(oldOtherLocation)
                    else
                        mDatabase.transactionDao.update(oldOtherLocation)
                }
            }
        } else if (newLocation != null) {
            newLocation.transactionId = oldTransaction.id
            mDatabase.transactionDao.add(newLocation)
            if (otherTransaction != null) {
                val oldOtherLocation = TransactionLocation().apply {
                    this.assignData(newLocation)
                    transactionId = otherTransaction.id
                    syncId = UUID.randomUUID()
                }
                mDatabase.transactionDao.add(oldOtherLocation)
            }
        }

        //Tags
        var currentTags = mDatabase.tagDao.getTags(oldTransaction.id)
        //Removing tags
        for (tag in currentTags) {
            if (newModel.Tags == null || !newModel.Tags!!.contains(tag)) {
                mDatabase.tagDao.removeTag(oldTransaction.id, tag)
                if (mDatabase.tagDao.isTagNotUsing(tag)) {
                    mDatabase.tagDao.removeTag(tag)
                }
            }
        }
        //Adding new tags
        if (newModel.Tags != null) {
            val allTags = mDatabase.tagDao.allTags
            for (tag in newModel.Tags!!) {
                if (!currentTags.contains(tag)) {
                    if (!allTags.contains(tag)) mDatabase.tagDao.insert(Tag(tag))
                    mDatabase.tagDao.addTag(oldTransaction.id, tag)
                }
            }
        }
        if (newModel.OtherTransaction != null && oldTransaction.otherTransactionId != null) {
            //Tags
            currentTags = mDatabase.tagDao.getTags(oldTransaction.otherTransactionId!!)
            //Removing tags
            for (tag in currentTags) {
                if (newModel.OtherTransaction!!.Tags == null || !newModel.OtherTransaction!!.Tags!!.contains(
                        tag
                    )
                ) {
                    mDatabase.tagDao.removeTag(oldTransaction.otherTransactionId!!, tag)
                }
                if (mDatabase.tagDao.isTagNotUsing(tag)) {
                    mDatabase.tagDao.removeTag(tag)
                }
            }
            //Adding new tags
            if (newModel.OtherTransaction!!.Tags != null) {
                val allTags = mDatabase.tagDao.allTags
                for (tag in newModel.OtherTransaction!!.Tags!!) {
                    if (!currentTags.contains(tag)) {
                        if (!allTags.contains(tag)) mDatabase.tagDao.insert(Tag(tag))
                        mDatabase.tagDao.addTag(oldTransaction.otherTransactionId!!, tag)
                    }
                }
            }
        }
        updateAccount(mDatabase.accountDao, accountToUpdate)
        val newTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction)
        eventBus.publish(
            EventQueue.TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification,
                true
            )
        )
        mSubject.onNext(0)
    }

    fun removeSyncTransaction(model: TransactionModel) {
        if (mDatabase.accountDao.find(model.Account) == null) return
        if (model.OtherTransaction != null &&
            mDatabase.accountDao.find(model.OtherTransaction!!.Account) == null
        ) return
        var transaction: Transaction? = mDatabase.transactionDao.find(
            model.Date, model.Amount!!.toDouble(),
            model.Account,
            model.Receiver,
            model.Category,
            model.Project
        )
            ?: return
        val accountToUpdate: MutableList<Int> = ArrayList()
        val transactionNotification = ModelFactory.toNotification(mDatabase, transaction)
        accountToUpdate.add(transaction!!.accountId)
        if (model.OtherTransaction != null) {
            transaction = mDatabase.transactionDao.find(
                model.OtherTransaction!!.Date, model.OtherTransaction!!.Amount!!.toDouble(),
                model.OtherTransaction!!.Account,
                model.OtherTransaction!!.Receiver,
                model.OtherTransaction!!.Category,
                model.OtherTransaction!!.Project
            )
            if (transaction != null) {
                accountToUpdate.add(transaction.accountId)
            }
        }
        updateAccount(mDatabase.accountDao, accountToUpdate)
        if (transaction != null) {
            mDatabase.transactionDao.removeTransaction(transaction)
        }
        eventBus.publish(
            EventQueue.TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(transactionNotification, null, true)
        )
        mSubject.onNext(0)
    }

    companion object {
        fun saveToCache(
            context: Context,
            oldModel: TransactionModel?,
            newModel: TransactionModel?
        ) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            val sender = preferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "") ?: ""
            for (subscriber in getSubscribers(preferences)) {
                try {
                    val bytes = XmlGeneratorFactory.serializeTransaction(
                        oldModel,
                        newModel,
                        sender,
                        subscriber
                    )
                        ?: continue
                    val filename =
                        Calendar.getInstance(TimeZone.getTimeZone("UTC")).time.time.toString() + "_" + sender + "_" + subscriber + ".xml"
                    val folder = File(context.filesDir.path + "/SyncSend")
                    if (!folder.exists()) {
                        if (!folder.mkdir()) break
                    }
                    val file = File(folder, filename)
                    val outputStream = FileOutputStream(file)
                    outputStream.write(bytes)
                    outputStream.close()
                } catch (e: Exception) {
                    val properties = hashMapOf(
                        "Source" to "saveToCache",
                        "Subscriber" to subscriber,
                        "OldModel" to (oldModel != null).toString(),
                        "NewModel" to (newModel != null).toString()
                    )
                    CrashesHelper.logError(e, properties)
                }
            }
        }

        private fun getSubscribers(sharedPreferences: SharedPreferences): List<String> {
            val value = sharedPreferences.getString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, "")
            val list = value?.split(",") ?: emptyList()
            return list.filter { it.isNotBlank() }
        }

        private fun parseLocationModel(elementNode: Node): LocationModel {
            val model = LocationModel()
            val nodes = elementNode.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                when (node.nodeName) {
                    "ID" -> model.ID = node.textContent
                    "Latitude" -> model.Latitude = node.textContent
                    "Longitude" -> model.Longitude = node.textContent
                    "Accuracy" -> model.Accuracy = node.textContent
                    "Altitude" -> model.Altitude = node.textContent
                    "AltitudeAccuracy" -> model.AltitudeAccuracy = node.textContent
                    "Source" -> model.Source = node.textContent
                }
            }
            return model
        }

        private fun parseTags(elementNode: Node): List<String>? {
            if (!elementNode.hasChildNodes()) return null
            val tags: MutableList<String> = ArrayList()
            val nodes = elementNode.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                if (node.nodeName == "string") tags.add(node.textContent)
            }
            return tags
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == PreferencesHelper.SHARED_DATA_ENABLED) {
            if (sharedPreferences!!.getBoolean(key, false)) {
                querySend()
                queryReceive()
            } else {
                val folder = File(mApp.filesDir.path + "/SyncSend")
                if (folder.exists()) {
                    val files = folder.listFiles()
                    if (files != null) {
                        for (file in files) {
                            if (!file.delete()) {
                                Log.d("", file.name)
                            }
                        }
                    }
                }
            }
        }
    }
}
