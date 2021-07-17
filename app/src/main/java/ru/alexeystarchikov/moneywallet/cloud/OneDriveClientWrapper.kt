package ru.alexeystarchikov.moneywallet.cloud

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.preference.PreferenceManager
import com.google.gson.GsonBuilder
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import com.onedrive.sdk.authentication.AuthorizationInterceptor
import com.onedrive.sdk.authentication.ClientAuthenticatorException
import com.onedrive.sdk.authentication.IAccountInfo
import com.onedrive.sdk.authentication.MSAAuthenticator
import com.onedrive.sdk.concurrency.DefaultExecutors
import com.onedrive.sdk.concurrency.ICallback
import com.onedrive.sdk.concurrency.IExecutors
import com.onedrive.sdk.concurrency.IProgressCallback
import com.onedrive.sdk.core.ClientException
import com.onedrive.sdk.core.DefaultClientConfig
import com.onedrive.sdk.core.OneDriveErrorCodes
import com.onedrive.sdk.extensions.*
import com.onedrive.sdk.http.DefaultHttpProvider
import com.onedrive.sdk.http.OneDriveServiceException
import com.onedrive.sdk.logger.DefaultLogger
import com.onedrive.sdk.logger.ILogger
import com.onedrive.sdk.logger.LoggerLevel
import com.onedrive.sdk.serializer.DefaultSerializer
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.*
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.lang.ref.WeakReference
import java.net.UnknownHostException
import java.util.*

class OneDriveClientWrapper(app: App) {
    private val mApp: WeakReference<App?>?
    var isRegistered: Boolean
        private set
    private var mClient: IOneDriveClient? = null
    private var mDeviceName: String?
    private val preferences: SharedPreferences
    private var mInitialising = false

    fun init(): Single<Boolean> {
        debugLog("init")
        mInitialising = true
        val single = Single.create { source: SingleEmitter<Boolean> ->
            debugLog("init -> Single.create")
            if (mClient == null) {
                OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(
                        mApp!!.get()!!.activity,
                        object : ICallback<IOneDriveClient?> {
                            override fun success(oneDriveClient: IOneDriveClient?) {
                                debugLog("init -> Single.create -> new client -> success")
                                mClient = oneDriveClient
                                mClient?.logger?.loggingLevel = LoggerLevel.Debug
                                source.onSuccess(true)
                            }

                            override fun failure(ex: ClientException) {
                                debugLog("init -> Single.create -> new client -> failure")
                                if (!ex.isError(OneDriveErrorCodes.AuthenticationCancelled) &&
                                    (ex.cause?.message == null || !ex.cause!!.message!!.contains("The user cancelled the login operation") && !ex.cause!!.message!!.contains(
                                        "The user has denied access to the scope requested by the client application"
                                    ))
                                ) {
                                    logClientException(ex, "init new")
                                }
                                mClient = null
                                //source.onError(ex);
                                source.onSuccess(false)
                            }
                        })
            } else {
                if (mClient!!.authenticator.accountInfo.isExpired) {
                    debugLog("init -> Single.create -> isExpired")
                    mClient!!.authenticator.loginSilent(object : ICallback<IAccountInfo?> {
                        override fun success(iAccountInfo: IAccountInfo?) {
                            debugLog("init -> Single.create -> client -> success")
                            source.onSuccess(true)
                        }

                        override fun failure(ex: ClientException) {
                            debugLog("init -> Single.create -> client -> failure")
                            logClientException(ex, "init renew")
                            mClient = null
                            //source.onError(ex);
                            source.onSuccess(false)
                        }
                    })
                } else {
                    debugLog("init -> Single.create -> !isExpired")
                    source.onSuccess(true)
                }
            }
        }
        return single
            .doOnSuccess { mInitialising = false }
            .doOnError { mInitialising = false }
    }

    fun signOut(): Single<Boolean> {
        return Single.create { source: SingleEmitter<Boolean> ->
            mClient?.authenticator?.logout(object : ICallback<Void> {
                override fun success(result: Void?) {
                    debugLog("signOut -> Single.create -> client -> success")
                    mClient = null
                    source.onSuccess(true)
                }

                override fun failure(ex: ClientException) {
                    debugLog("signOut -> Single.create -> client -> failure")
                    logClientException(ex, "sign-out")
                    source.onSuccess(false)
                }

            }) ?: source.onSuccess(true)
        }
    }

    val subscribers: Observable<String>
        get() {
            debugLog("getSubscribers")
            return Observable.create { o: ObservableEmitter<String> ->
                debugLog("getSubscribers -> Observable.create")
                val endFolder: ICallback<Item> = object : ICallback<Item> {
                    override fun success(item: Item) {
                        debugLog("getSubscribers -> Observable.create (endFolder) -> success")
                        mClient!!
                            .drive
                            .getItems(item.id)
                            .children
                            .buildRequest()[object : ICallback<IItemCollectionPage> {
                            override fun success(iItemCollectionPage: IItemCollectionPage) {
                                debugLog("getSubscribers -> Observable.create (endFolder) -> success -> getChildren -> success")
                                iItemCollectionPage.currentPage.forEach { o.onNext(it.name) }
                                iItemCollectionPage.nextPage?.buildRequest()?.get(this)
                                    ?: o.onComplete()
                            }

                            override fun failure(ex: ClientException) {
                                debugLog("getSubscribers -> Observable.create (endFolder) -> success -> getChildren -> failure")
                                logClientException(ex, "getSubscribers get children")
                                o.onError(ex)
                            }
                        }]
                    }

                    override fun failure(ex: ClientException) {
                        debugLog("getSubscribers -> Observable.create (endFolder) -> failure")
                        logClientException(ex, "getSubscribers ")
                        o.onError(ex)
                    }
                }
                val syncFolder: ICallback<Item> = object : ICallback<Item> {
                    override fun success(item: Item) {
                        debugLog("getSubscribers -> Observable.create (syncFolder) -> success")
                        endFolder.success(item)
                    }

                    override fun failure(ex: ClientException) {
                        debugLog("getSubscribers -> Observable.create (syncFolder) -> failure (create dest folder)")
                        val sItem = Item()
                        sItem.name = "Synchronization"
                        sItem.folder = Folder()
                        mClient!!.drive.root.getItemWithPath("MoneyWallet").children.buildRequest()
                            .post(sItem, this)
                    }
                }
                val mwFolder: ICallback<Item> = object : ICallback<Item> {
                    override fun success(item: Item) {
                        debugLog("getSubscribers -> Observable.create (mwFolder) -> success (get sync folder)")
                        mClient!!.drive.getItems(item.id).getItemWithPath("Synchronization")
                            .buildRequest()[syncFolder]
                    }

                    override fun failure(ex: ClientException) {
                        debugLog("getSubscribers -> Observable.create (mwFolder) -> failure (create mw folder)")
                        val mwItem = Item()
                        mwItem.name = "MoneyWallet"
                        mwItem.folder = Folder()
                        mClient!!.drive.root.children.buildRequest().post(mwItem, this)
                    }
                }
                if (mClient == null) {
                    debugLog("getSubscribers -> Observable.create -> new client")
                    OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(
                            mApp!!.get()!!.activity,
                            object : ICallback<IOneDriveClient?> {
                                override fun success(oneDriveClient: IOneDriveClient?) {
                                    debugLog("getSubscribers -> Observable.create -> new client -> success (get mw folder)")
                                    mClient = oneDriveClient
                                    mClient?.logger?.loggingLevel = LoggerLevel.Debug
                                    mClient!!.drive.root.getItemWithPath("MoneyWallet")
                                        .buildRequest()[mwFolder]
                                }

                                override fun failure(ex: ClientException) {
                                    logClientException(ex, "getSubscribers new client")
                                }
                            })
                } else {
                    debugLog("getSubscribers -> Observable.create -> client (get mw folder)")
                    mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[mwFolder]
                }
            } //.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread());
        }

    fun unregister(deviceName: String?, unRegisterListener: ((Boolean) -> Unit)) {
        val endFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                mClient!!
                    .drive
                    .getItems(item.id)
                    .children
                    .buildRequest()[object : ICallback<IItemCollectionPage> {
                    override fun success(iItemCollectionPage: IItemCollectionPage) {
                        var hasFolder = false
                        iItemCollectionPage.currentPage.firstOrNull { it.name == deviceName }?.let {
                            hasFolder = true
                            mClient!!
                                .drive
                                .getItems(it.id)
                                .buildRequest()
                                .delete(object : ICallback<Void?> {
                                    override fun success(aVoid: Void?) {
                                        isRegistered = false
                                        preferences
                                            .edit()
                                            .putBoolean(FIELD_REGISTERED, isRegistered)
                                            .apply()
                                        unRegisterListener.invoke(true)
                                    }

                                    override fun failure(ex: ClientException) {
                                        logClientException(ex, "unregister folder removal")
                                        unRegisterListener.invoke(false)
                                    }
                                })
                        }
                        if (!hasFolder) {
                            isRegistered = false
                            preferences
                                .edit()
                                .putBoolean(FIELD_REGISTERED, isRegistered)
                                .apply()
                            unRegisterListener.invoke(true)
                        }
                    }

                    override fun failure(ex: ClientException) {
                        unRegisterListener.invoke(false)
                    }
                }]
            }

            override fun failure(ex: ClientException) {
                logClientException(ex, "unregister endFolder")
                unRegisterListener.invoke(false)
            }
        }
        val syncFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                endFolder.success(item)
            }

            override fun failure(ex: ClientException) {
                val sItem = Item()
                sItem.name = "Synchronization"
                sItem.folder = Folder()
                mClient!!.drive.root.getItemWithPath("MoneyWallet").children.buildRequest()
                    .post(sItem, this)
            }
        }
        val mwFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                mClient!!.drive.getItems(item.id).getItemWithPath("Synchronization")
                    .buildRequest()[syncFolder]
            }

            override fun failure(ex: ClientException) {
                val mwItem = Item()
                mwItem.name = "MoneyWallet"
                mwItem.folder = Folder()
                mClient!!.drive.root.children.buildRequest().post(mwItem, this)
            }
        }
        if (mClient == null) {
            OneDriveClient.Builder()
                .fromConfig(mOneDriveConfig)
                .loginAndBuildClient(mApp!!.get()!!.activity, object : ICallback<IOneDriveClient?> {
                    override fun success(oneDriveClient: IOneDriveClient?) {
                        mClient = oneDriveClient
                        mClient?.logger?.loggingLevel = LoggerLevel.Debug
                        mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[mwFolder]
                    }

                    override fun failure(ex: ClientException) {
                        logClientException(ex, "unregister new client")
                        unRegisterListener.invoke(false)
                    }
                })
        } else {
            mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[mwFolder]
        }
    }

    private fun doRegister(deviceName: String, registerListener: ((Boolean) -> Unit)) {
        val endFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                val dItem = Item()
                dItem.name = deviceName
                dItem.folder = Folder()
                mClient!!
                    .drive
                    .getItems(item.id)
                    .children
                    .buildRequest()
                    .post(dItem, object : ICallback<Item?> {
                        override fun success(item: Item?) {
                            mDeviceName = deviceName
                            isRegistered = true
                            preferences
                                .edit()
                                .putString(FIELD_DEVICE_NAME, mDeviceName)
                                .putBoolean(FIELD_REGISTERED, isRegistered)
                                .apply()
                            registerListener.invoke(true)
                        }

                        override fun failure(ex: ClientException) {
                            logClientException(
                                ex,
                                "doRegister creating folder",
                                hashMapOf(
                                    "deviceName" to deviceName,
                                    "item.id" to item.id,
                                    "item.name" to item.name,
                                    "item.webUrl" to item.webUrl,
                                    "item.parentReference.id" to item.parentReference.id,
                                    "item.parentReference.path" to item.parentReference.path,
                                    "item.parentReference.driveId" to item.parentReference.driveId,
                                    "item.parentReference.getRawObject().toString()" to item.parentReference.rawObject.toString(),
                                    "item.getRawObject().toString()" to item.rawObject.toString()
                                ),
                                ErrorAttachmentLog.attachmentWithText(
                                    item.rawObject.toString(),
                                    "item.getRawObject"
                                ),
                                ErrorAttachmentLog.attachmentWithText(
                                    item.parentReference.rawObject.toString(),
                                    "item.parentReference.getRawObject"
                                )
                            )
                            registerListener.invoke(false)
                        }
                    })
            }

            override fun failure(ex: ClientException) {
                logClientException(ex, "doRegister endFolder")
                registerListener.invoke(false)
            }
        }
        val syncFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                endFolder.success(item)
            }

            override fun failure(ex: ClientException) {
                val sItem = Item()
                sItem.name = "Synchronization"
                sItem.folder = Folder()
                mClient!!.drive.root.getItemWithPath("MoneyWallet").children.buildRequest()
                    .post(sItem, this)
            }
        }
        val mwFolder: ICallback<Item> = object : ICallback<Item> {
            override fun success(item: Item) {
                mClient!!.drive.getItems(item.id).getItemWithPath("Synchronization")
                    .buildRequest()[syncFolder]
            }

            override fun failure(ex: ClientException) {
                val mwItem = Item()
                mwItem.name = "MoneyWallet"
                mwItem.folder = Folder()
                mClient!!.drive.root.children.buildRequest().post(mwItem, this)
            }
        }
        if (mClient == null) {
            OneDriveClient.Builder()
                .fromConfig(mOneDriveConfig)
                .loginAndBuildClient(mApp!!.get()!!.activity, object : ICallback<IOneDriveClient?> {
                    override fun success(oneDriveClient: IOneDriveClient?) {
                        mClient = oneDriveClient
                        mClient?.logger?.loggingLevel = LoggerLevel.Debug
                        mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[mwFolder]
                    }

                    override fun failure(ex: ClientException) {
                        logClientException(ex, "doRegister new client")
                        registerListener.invoke(false)
                    }
                })
        } else {
            mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[mwFolder]
        }
    }

    fun register(deviceName: String, registerListener: ((Boolean) -> Unit)) {
        if (isRegistered && mDeviceName != deviceName) {
            unregister(mDeviceName) { success ->
                if (success) {
                    doRegister(deviceName, registerListener)
                } else {
                    registerListener.invoke(false)
                }
            }
        } else {
            doRegister(deviceName, registerListener)
        }
    }

    private fun createSubscriberFolder(subscriber: String?): Single<Item> {
        debugLog("createSubscriberFolder")
        return Single.create { o: SingleEmitter<Item> ->
            mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[object :
                ICallback<Item> {
                override fun success(mwItem: Item) {
                    debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success")
                    mClient!!.drive.getItems(mwItem.id).getItemWithPath("Synchronization")
                        .buildRequest()[object : ICallback<Item> {
                        override fun success(syncItem: Item) {
                            debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success")
                            mClient!!.drive.getItems(syncItem.id).getChildren(subscriber)
                                .buildRequest()[object : ICallback<Item> {
                                override fun success(item: Item) {
                                    debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> success")
                                    o.onSuccess(item)
                                }

                                override fun failure(ex: ClientException) {
                                    debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure")
                                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                        debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure (create item)")
                                        val newItem = Item()
                                        newItem.name = subscriber
                                        newItem.folder = Folder()
                                        mClient!!.drive.getItems(syncItem.id).children.buildRequest()
                                            .post(newItem, this)
                                    } else {
                                        debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure (error)")
                                        logClientException(
                                            ex,
                                            "createSubscriberFolder Synchronization -> get item"
                                        )
                                        o.onError(ex)
                                    }
                                }
                            }]
                        }

                        override fun failure(ex: ClientException) {
                            debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure")
                            if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure (create sync)")
                                val newItem = Item()
                                newItem.name = "Synchronization"
                                newItem.folder = Folder()
                                mClient!!.drive.getItems(mwItem.id).children.buildRequest()
                                    .post(newItem, this)
                            } else {
                                debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure (error)")
                                logClientException(ex, "createSubscriberFolder Synchronization")
                                o.onError(ex)
                            }
                        }
                    }]
                }

                override fun failure(ex: ClientException) {
                    debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> failure")
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> failure (create folder)")
                        val newItem = Item()
                        newItem.name = "MoneyWallet"
                        newItem.folder = Folder()
                        mClient!!.drive.root.children.buildRequest().post(newItem, this)
                    } else {
                        debugLog("createSubscriberFolder -> Single.create -> MoneyWallet -> failure (error)")
                        logClientException(ex, "createSubscriberFolder MoneyWallet")
                        o.onError(ex)
                    }
                }
            }]
        }
    }

    private fun createBackupFolder(): Single<Item> {
        return Single.create { o: SingleEmitter<Item> ->
            mClient!!.drive.root.getItemWithPath("MoneyWallet").buildRequest()[object :
                ICallback<Item> {
                override fun success(mwItem: Item) {
                    mClient!!.drive.getItems(mwItem.id).getItemWithPath("Backup")
                        .buildRequest()[object : ICallback<Item> {
                        override fun success(syncItem: Item) {
                            o.onSuccess(syncItem)
                        }

                        override fun failure(ex: ClientException) {
                            if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                val newItem = Item()
                                newItem.name = "Backup"
                                newItem.folder = Folder()
                                mClient!!.drive.getItems(mwItem.id).children.buildRequest()
                                    .post(newItem, this)
                            } else {
                                logClientException(ex, "createBackupFolder MoneyWallet->Backup")
                                o.onError(ex)
                            }
                        }
                    }]
                }

                override fun failure(ex: ClientException) {
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        val newItem = Item()
                        newItem.name = "MoneyWallet"
                        newItem.folder = Folder()
                        mClient!!.drive.root.children.buildRequest().post(newItem, this)
                    } else {
                        logClientException(ex, "createBackupFolder MoneyWallet")
                        o.onError(ex)
                    }
                }
            }]
        }
    }

    fun sendTransaction(subscriber: String, filename: String, content: ByteArray): Completable {
        debugLog("sendTransaction")
        return Completable.create { o: CompletableEmitter ->
            debugLog("sendTransaction -> Completable.create")
            val path = "MoneyWallet/Synchronization/$subscriber"
            val folderCallback: ICallback<Item> = object : ICallback<Item> {
                override fun success(item: Item) {
                    debugLog("sendTransaction -> Completable.create -> folderCallback -> success")
                    mClient!!
                        .drive
                        .getItems(item.id)
                        .children
                        .byId(filename)
                        .content
                        .buildRequest()
                        .put(content, object : ICallback<Item?> {
                            override fun success(item: Item?) {
                                o.onComplete()
                            }

                            override fun failure(ex: ClientException) {
                                logClientException(ex, "sendTransaction content")
                                o.onError(ex)
                            }
                        })
                }

                override fun failure(ex: ClientException) {
                    debugLog("sendTransaction -> Completable.create -> folderCallback -> failure")
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        debugLog("sendTransaction -> Completable.create -> folderCallback -> failure (create folder)")
                        createSubscriberFolder(subscriber).doOnSuccess { item: Item -> success(item) }
                            .subscribe()
                    } else {
                        if (ex.cause is ClientAuthenticatorException) {
                            mClient?.authenticator?.logout()
                            mClient = null
                            sendTransaction(subscriber, filename, content)
                                .subscribe(
                                    { o.onComplete() },
                                    { t ->
                                        CrashesHelper.logError(
                                            t,
                                            mutableMapOf("source" to "sendTransaction.ClientAuthenticatorException.sendTransaction")
                                        )
                                        o.onError(t)
                                    }
                                )
                        } else {
                            debugLog("sendTransaction -> Completable.create -> folderCallback -> failure (error)")
                            logClientException(ex, "sendTransaction folderCallback")
                            o.onError(ex)
                        }
                    }
                }
            }
            if (mClient == null) {
                debugLog("sendTransaction -> Completable.create -> new client")
                OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(
                        mApp!!.get()!!.activity,
                        object : ICallback<IOneDriveClient?> {
                            override fun success(oneDriveClient: IOneDriveClient?) {
                                debugLog("sendTransaction -> Completable.create -> new client -> success (get folder)")
                                mClient = oneDriveClient
                                mClient?.logger?.loggingLevel = LoggerLevel.Debug
                                mClient!!.drive.root.getItemWithPath(path)
                                    .buildRequest()[folderCallback]
                            }

                            override fun failure(ex: ClientException) {
                                debugLog("sendTransaction -> Completable.create -> new client -> failure")
                                logClientException(ex, "sendTransaction new client")
                                o.onError(ex)
                            }
                        })
            } else {
                debugLog("sendTransaction -> Completable.create -> client -> get folder")
                mClient!!.drive.root.getItemWithPath(path).buildRequest()[folderCallback]
            }
        }
    }

    //    @SuppressWarnings("unchecked")
    fun getTransactions(subscriber: String): Observable<ByteArray> {
        debugLog("getTransactions ($subscriber)")
        return Observable.create { o: ObservableEmitter<Item> ->
            debugLog("getTransactions ($subscriber) -> Observable.create")
            if (!isNetworkEnabled) {
                o.onComplete()
                return@create
            }
            val path = String.format("MoneyWallet/Synchronization/%s", subscriber)
            val itemsCallback: ICallback<IItemCollectionPage> =
                object : ICallback<IItemCollectionPage> {
                    override fun success(collection: IItemCollectionPage) {
                        debugLog("getTransactions ($subscriber) -> Observable.create -> itemsCallback -> success")
                        collection.currentPage.forEach { o.onNext(it) }
                        collection.nextPage?.buildRequest()?.get(this) ?: o.onComplete()
                    }

                    override fun failure(ex: ClientException) {
                        if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                            //Creating path
                            doRegister(subscriber) { o.onComplete() }
                        } else {
                            if (ex.isError(OneDriveErrorCodes.GeneralException) && ex.cause is UnknownHostException) {
                                // Ignoring error "Host not found"
                                // Maybe problem with the network
                                o.onComplete()
                            } else {
                                debugLog("getTransactions ($subscriber) -> Observable.create -> itemsCallback -> failure")
                                logClientException(
                                    ex,
                                    "getTransactions ($subscriber) -> Observable.create -> itemsCallback -> failure"
                                )
                                o.onError(ex)
                            }
                        }
                    }
                }
            if (mClient == null) {
                debugLog("getTransactions ($subscriber) -> Observable.create -> new client")
                OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(
                        mApp!!.get()!!.activity,
                        object : ICallback<IOneDriveClient?> {
                            override fun success(oneDriveClient: IOneDriveClient?) {
                                debugLog("getTransactions ($subscriber) -> Observable.create -> new client -> success (get item)")
                                mClient = oneDriveClient
                                mClient?.logger?.loggingLevel = LoggerLevel.Debug
                                mClient!!
                                    .drive
                                    .root
                                    .getItemWithPath(path)
                                    .children
                                    .buildRequest()[itemsCallback]
                            }

                            override fun failure(ex: ClientException) {
                                debugLog("getTransactions ($subscriber) -> Observable.create -> new client -> failure")
                                logClientException(
                                    ex,
                                    "getTransactions ($subscriber) -> Observable.create -> new client -> failure"
                                )
                                o.onError(ex)
                            }
                        })
            } else {
                debugLog("getTransactions ($subscriber) -> Observable.create -> client (get item)")
                mClient!!
                    .drive
                    .root
                    .getItemWithPath(path)
                    .children
                    .buildRequest()[itemsCallback]
            }
        }
            .onErrorReturnItem(Item())
            .filter { x: Item -> !x.id.isNullOrBlank() }
            .subscribeOn(Schedulers.io())
            .observeOn(Schedulers.io())
            .concatMap { itemId: Item ->
                Observable.create { o: ObservableEmitter<StringStream> ->
                    mClient!!
                        .drive
                        .getItems(itemId.id)
                        .content
                        .buildRequest()[object : ICallback<InputStream> {
                        override fun success(inputStream: InputStream) {
                            debugLog("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (get stream) -> success with " + itemId.name)
                            o.onNext(StringStream(itemId.id, inputStream))
                            o.onComplete()
                        }

                        override fun failure(ex: ClientException) {
                            if (ex.isError(OneDriveErrorCodes.ItemNotFound))
                                o.onComplete()
                            else {
                                debugLog("getTransactions ($subscriber) -> Observable.create -> concatMap (get stream) -> failure")
                                logClientException(ex, "getTransactions item")
                                o.onError(ex)
                            }
                        }
                    }]
                }
            }
            .onErrorReturnItem(StringStream("", null))
            .filter { it.string.isNotBlank() }
            .concatMap { pair ->
                debugLog("getTransactions ($subscriber) -> Observable.create -> concatMap (read stream)")
                Observable.create { o: ObservableEmitter<StringBytes> ->
                    debugLog("ReadStreamTask ($subscriber) : ${pair.string}")
                    val buffer = ByteArrayOutputStream()
                    var nRead: Int
                    val data = ByteArray(16384)
                    try {
                        while (pair.stream!!.read(data, 0, data.size).also { nRead = it } != -1) {
                            buffer.write(data, 0, nRead)
                        }
                        buffer.flush()
                        debugLog("ReadStreamTask ($subscriber) done")
                        o.onNext(StringBytes(pair.string, buffer.toByteArray()))
                        o.onComplete()
                    } catch (e: IOException) {
                        debugLog("ReadStreamTask ($subscriber) catch error")
                        o.onError(e)
                    }
                }.subscribeOn(Schedulers.io())
            }
            .concatMap { data: StringBytes ->
                Observable.create { o: ObservableEmitter<ByteArray> ->
                    val itemId = data.string
                    val bytes = data.bytes
                    debugLog("getTransactions ($subscriber) -> Observable.create -> concatMap (delete item)")
                    mClient!!.drive.getItems(itemId).buildRequest()
                        .delete(object : ICallback<Void?> {
                            override fun success(aVoid: Void?) {
                                debugLog("getTransactions ($subscriber) -> Observable.create -> concatMap (delete item) -> success")
                                o.onNext(bytes)
                                o.onComplete()
                            }

                            override fun failure(ex: ClientException) {
                                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                    o.onComplete()
                                } else {
                                    debugLog("getTransactions ($subscriber) -> Observable.create -> concatMap (delete item) -> failure")
                                    logClientException(ex, "getTransactions delete item")
                                    o.onError(ex)
                                }
                            }
                        })
                }
            }
            .subscribeOn(Schedulers.io())
            .observeOn(Schedulers.io())
    }

    internal class StringStream(var string: String, var stream: InputStream?)
    internal class StringBytes(var string: String, var bytes: ByteArray)

    fun getQuota(): Observable<Quota> {
        return Observable.create { o: ObservableEmitter<Quota> ->
            val callback: ICallback<Drive> = object : ICallback<Drive> {
                override fun success(result: Drive) {
                    debugLog("getQuota -> Observable.create -> callback -> success")
                    o.onNext(result.quota)
                    o.onComplete()
                }

                override fun failure(ex: ClientException) {
                    debugLog("getQuota -> Observable.create -> callback -> failure")
                    logClientException(ex, "getQuota -> Observable.create -> callback -> failure")
                    o.onError(ex)
                }

            }

            if (mClient == null) {
                debugLog("getQuota -> Observable.create -> new client")
                OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(mApp!!.get()!!.activity, object : ICallback<IOneDriveClient?> {
                        override fun success(oneDriveClient: IOneDriveClient?) {
                            debugLog("getQuota -> Observable.create -> new client -> success (get drive)")
                            mClient = oneDriveClient
                            mClient?.logger?.loggingLevel = LoggerLevel.Debug
                            mClient?.drive?.buildRequest()?.get(callback) ?: o.onComplete()
                        }

                        override fun failure(ex: ClientException) {
                            debugLog("getQuota -> Observable.create -> new client -> failure")
                            logClientException(ex, "getQuota -> Observable.create -> new client -> failure")
                            o.onError(ex)
                        }
                    })
            } else {
                debugLog("getQuota -> Observable.create -> client (get drive)")
                mClient?.drive?.buildRequest()?.get(callback) ?: o.onComplete()
            }
        }
    }

    @Suppress("DEPRECATION")
    val isNetworkEnabled: Boolean
        get() {
            if (mApp?.get()?.activity == null) return false
            val connectivityManager =
                mApp.get()?.activity?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (connectivityManager != null) {
                val useWiFi = PreferenceManager.getDefaultSharedPreferences(mApp.get()!!.activity)
                    .getBoolean("sync_use_wifi_only", false)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val currentNetwork = connectivityManager.activeNetwork
                    val caps = connectivityManager.getNetworkCapabilities(currentNetwork)
                        ?: return false
                    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED
                    ) &&
                            (!useWiFi || caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
                }

                val activeNetwork = connectivityManager.activeNetworkInfo
                return activeNetwork != null && activeNetwork.isConnected && (!useWiFi || activeNetwork.type == ConnectivityManager.TYPE_WIFI)
            }
            return false
        }

    val isInitialized: Single<Boolean>
        get() {
            if (mInitialising) return Single.just(false)
            val logger: ILogger = DefaultLogger()
            val executors: IExecutors = DefaultExecutors(logger)
            mMsaAuthenticator.init(
                executors,
                DefaultHttpProvider(
                    DefaultSerializer(logger),
                    AuthorizationInterceptor(mMsaAuthenticator, logger),
                    executors,
                    logger
                ),
                mApp!!.get()!!.activity,
                logger
            )
            return Single.create { source: SingleEmitter<Any> ->
                if (mMsaAuthenticator.accountInfo != null && !mMsaAuthenticator.accountInfo.isExpired) {
                    source.onSuccess(true)
                } else {
                    mMsaAuthenticator.loginSilent(object : ICallback<IAccountInfo?> {
                        override fun success(iAccountInfo: IAccountInfo?) {
                            source.onSuccess(iAccountInfo != null && !iAccountInfo.isExpired)
                        }

                        override fun failure(ex: ClientException) {
                            source.onSuccess(false)
                        }
                    })
                }
            }.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread())
                .map { x: Any -> x as Boolean }
        }

    /**
     * Send database backup file
     *
     * @param content  Bytes to end
     * @param filename Desired filename
     * @return Upload progress 0-100
     */
    fun sendBackup(content: ByteArray?, filename: String?): Observable<Int> {
        return Observable.create { o: ObservableEmitter<Int> ->
            val path = "MoneyWallet/Backup"
            val folderCallback: ICallback<Item> = object : ICallback<Item> {
                override fun success(item: Item) {
                    mClient!!
                        .drive
                        .getItems(item.id)
                        .children
                        .byId(filename)
                        .content
                        .buildRequest()
                        .put(content, object : IProgressCallback<Item> {
                            override fun progress(current: Long, max: Long) {
                                o.onNext((current / max.toDouble() * 100).toInt())
                            }

                            override fun success(item: Item) {
                                o.onComplete()
                            }

                            override fun failure(ex: ClientException) {
                                o.onError(ex)
                            }
                        })
                }

                override fun failure(ex: ClientException) {
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        createBackupFolder().doOnSuccess { item: Item -> success(item) }.subscribe()
                    } else {
                        o.onError(ex)
                    }
                }
            }
            if (mClient == null) {
                OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(
                        mApp!!.get()!!.activity,
                        object : ICallback<IOneDriveClient?> {
                            override fun success(oneDriveClient: IOneDriveClient?) {
                                mClient = oneDriveClient
                                mClient?.logger?.loggingLevel = LoggerLevel.Debug
                                mClient!!.drive.root.getItemWithPath(path)
                                    .buildRequest()[folderCallback]
                            }

                            override fun failure(ex: ClientException) {
                                o.onError(ex)
                            }
                        })
            } else {
                mClient!!.drive.root.getItemWithPath(path).buildRequest()[folderCallback]
            }
        }.distinctUntilChanged()
    }

    private fun logClientException(exception: ClientException, source: String) {
        val map: MutableMap<String, String> = HashMap()
        for (code in OneDriveErrorCodes.values()) {
            if (exception.isError(code)) {
                map["Code name"] = code.name
                map["Code string"] = code.toString()
                map["Code int"] = code.ordinal.toString()
                break
            }
        }
        if (exception is OneDriveServiceException) {
            map["OneDriveServiceException.message"] = exception.getMessage(true)
            map["OneDriveServiceException.serviceError"] =
                GsonBuilder().create().toJson(exception.serviceError)
        }
        logClientException(exception, source, map)
    }

    private fun logClientException(
        exception: ClientException,
        source: String,
        other: Map<String, String>,
        vararg attachments: ErrorAttachmentLog
    ) {
        val properties = mutableMapOf("Source" to source)
        properties.putAll(other)
        for (field in ClientException::class.java.declaredFields) {
            if (field.name == "mErrorCode") {
                field.isAccessible = true
                try {
                    val obj = field[exception]
                    if (obj != null) properties["ErrorCode"] = obj.toString()
                } catch (ignored: IllegalAccessException) {
                }
                break
            }
        }
        CrashesHelper.logError(exception, properties, *attachments)
    }

    private val mMsaAuthenticator: MSAAuthenticator = object : MSAAuthenticator() {
        override fun getClientId(): String {
            return "30f8b66a-50e7-4c81-8090-ff3d2fd0b960"
        }

        override fun getScopes(): Array<String> {
            return arrayOf("wl.offline_access", "onedrive.readwrite")
        }
    }
    private val mOneDriveConfig = DefaultClientConfig.createWithAuthenticator(mMsaAuthenticator)

    companion object {
        private val PREFERENCES_NAME = OneDriveClientWrapper::class.java.name
        private const val FIELD_DEVICE_NAME = "DeviceName"
        private const val FIELD_REGISTERED = "Registered"

        private fun debugLog(message: String) {
            android.util.Log.d(
                OneDriveClientWrapper::class.java.simpleName,
                "Thread " + Thread.currentThread().name + ": " + message
            )
        }

        fun isSharedDataEnabled(context: Context?): Boolean {
            if (context != null) {
                val preferences = PreferenceManager.getDefaultSharedPreferences(context)
                if (preferences != null) {
                    return preferences.getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
                }
            }
            return false
            //        return PreferenceManager.getDefaultSharedPreferences(mApp.get().getActivity())
//                .getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false);
        }
    }

    init {
        mApp = WeakReference(app)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(app.activity)
        preferences =
            app.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (sharedPreferences.contains(OneDriveClientWrapper::class.java.name + FIELD_DEVICE_NAME)) {
            preferences.edit()
                .putString(
                    FIELD_DEVICE_NAME,
                    sharedPreferences.getString(
                        FIELD_DEVICE_NAME,
                        sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
                    )
                )
                .putBoolean(FIELD_REGISTERED, sharedPreferences.getBoolean(FIELD_REGISTERED, false))
                .apply()
            sharedPreferences.edit()
                .remove(OneDriveClientWrapper::class.java.name + "." + FIELD_DEVICE_NAME)
                .remove(OneDriveClientWrapper::class.java.name + "." + FIELD_REGISTERED)
                .apply()
        }
        mDeviceName = preferences.getString(
            FIELD_DEVICE_NAME,
            sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
        )
        isRegistered = preferences.getBoolean(FIELD_REGISTERED, false)
    }
}
