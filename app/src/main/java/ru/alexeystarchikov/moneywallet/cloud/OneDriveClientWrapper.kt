package ru.alexeystarchikov.moneywallet.cloud

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.preference.PreferenceManager
import com.google.gson.GsonBuilder
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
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
import com.onedrive.sdk.http.DefaultHttpProvider
import com.onedrive.sdk.http.OneDriveServiceException
import com.onedrive.sdk.logger.DefaultLogger
import com.onedrive.sdk.logger.ILogger
import com.onedrive.sdk.logger.LoggerLevel
import com.onedrive.sdk.serializer.DefaultSerializer
import com.onedrive.sdk.extensions.*
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.*
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.cloud.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.models.ItemsWrapper
import ru.alexeystarchikov.moneywallet.cloud.models.Quota
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.lang.ref.WeakReference
import java.net.UnknownHostException
import java.util.*

class OneDriveClientWrapper(
    app: App,
    private val authenticator: OneDriveAuthenticator
) : OneDriveService {
    private interface OneDriveInterface {
        @GET("drive")
        suspend fun getDrive(@Header("AuthHeader") authHeader: String): Drive

        @GET("me/drive/root:{item-path}")
        suspend fun getItemByPath(
            @Header("AuthHeader") authHeader: String,
            @Path("item-path") path: String
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item?

        @POST("me/drive/items/{parent-item-id}/children")
        suspend fun createFolder(
            @Header("AuthHeader") authHeader: String,
            @Path("parent-item-id") parentId: String,
            @Body item: ru.alexeystarchikov.moneywallet.cloud.models.Item
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item

        @POST("me/drive/children")
        suspend fun createRootFolder(
            @Header("AuthHeader") authHeader: String,
            @Body item: ru.alexeystarchikov.moneywallet.cloud.models.Item
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item

        @GET("drive/items/{item-id}/children")
        suspend fun listChildren(
            @Header("AuthHeader") authHeader: String,
            @Path("item-id") parentId: String
        ): ItemsWrapper
    }

//    ### 1
//    GET https://graph.microsoft.com/v1.0/drive/items/7DAD8155E739BA4C!203034/children
//    Authorization: Bearer EwCQA8l6BAAU6k7+XVQzkGyMv7VHB/h4cHbJYRAAAXIly2B/PbYu2ue+4ze/6IgCeaHWJFs7x5i9IBU8uKidFvObb8cbkUHECqrniTXxTq3vEDvhpV9D8+8jTz/87a/VgyXcshZEEE97gz9sYFD8xZrOSRSQWLFI1P3Hy9kUKLVHVBoLwNawcrnAXP0HfLJxX/7VPHZkqi+tNhlSOGvd86RxOgTsKwD+ouExAU8gwoQNw1ym7d5ckxkWqSCAPSClKt0occZ0YTIaoD0tLzg8IQepsIdTYT7D5TrCW7W+ExFte/g8vk9VXdLOYqn4sewJJC+KUI9vywSKcnf/OnS2imhSvfjeyGAap18YCLUQaiDJYAbMdx/9E4V87qDCd6UDZgAACAlXBNnoStA1YAKw83/kRR/ygkCOXG1h6aaEWrx3xUZD9MO6wz3GMhdxt7vnwV1OOxXC9f6mPWiUADcTSJl5znh9HTUGTBaO1iUcQ2KkFkDpitTxiKkpEgaSOeCRcHS+88mRx+KTkOiTDk3mpeFCUMJqdcGBto3qmnOPzAXE5hP0lvWLpYLAg2O/fFs+Q6ON4bpAFFwfD1V9a6wXJTycDmOTJGwlkItKaFNvnXuNsDwXfFXwRHvQZTP7y8NRI6gh+Dx737+I6i8CzdAR1H8vhzsnpJHi23owiPVOfn0XB73xIczN8S1JHc3bduFWlcalLNut2e6HFdSUBo2vcnzkrB0BmtaDvsVv6DhnNMiGuvfhhYMo42/Wm28t/v7DWHDD14vVx0ElE/kH0qdpbCF3JkPfB5L6aERV9pgjmYaiW1kaL77fDg9/jgSnSXf9U7jKKfCCfGWNY+OnCGxI+n73RSlQHisQxW5laKuBDIUjFThgBirSjRJqOWPbPdOlRB84OUQJop4PbQLyD2paKx0QCV1Zfwx8R2CcW3dHvRRyuRkzNb23PX4YehAFUNq5hLUMaC4vRz3wGucPwBtwqAmTtO1uHrKd01BHCKs0JOMIWij+kcRQbWmYxkFs1Rc4Gw56Ljs8Vn6TF37DNe65r2nhrsxXFFKvr7UaVSeeVdLGluhi5AJEhcGErOyY9UNDTMDyG9W5r0NbF2f/RtaA4Hwdmm4DX1oqjTgfZImrUHyXGmnUQ7xhUuVRUHnBhndH4ydit0+wvHQ3Tu+Y5Ps7kNzvMxKtLm1zczE0pS0ePAn5FbE1SGk/fi5o2PLweJoC
//
//    ### 2
//    GET https://graph.microsoft.com/v1.0/drive/root:/MoneyWallet
//    Authorization: Bearer EwCQA8l6BAAU6k7+XVQzkGyMv7VHB/h4cHbJYRAAAXIly2B/PbYu2ue+4ze/6IgCeaHWJFs7x5i9IBU8uKidFvObb8cbkUHECqrniTXxTq3vEDvhpV9D8+8jTz/87a/VgyXcshZEEE97gz9sYFD8xZrOSRSQWLFI1P3Hy9kUKLVHVBoLwNawcrnAXP0HfLJxX/7VPHZkqi+tNhlSOGvd86RxOgTsKwD+ouExAU8gwoQNw1ym7d5ckxkWqSCAPSClKt0occZ0YTIaoD0tLzg8IQepsIdTYT7D5TrCW7W+ExFte/g8vk9VXdLOYqn4sewJJC+KUI9vywSKcnf/OnS2imhSvfjeyGAap18YCLUQaiDJYAbMdx/9E4V87qDCd6UDZgAACAlXBNnoStA1YAKw83/kRR/ygkCOXG1h6aaEWrx3xUZD9MO6wz3GMhdxt7vnwV1OOxXC9f6mPWiUADcTSJl5znh9HTUGTBaO1iUcQ2KkFkDpitTxiKkpEgaSOeCRcHS+88mRx+KTkOiTDk3mpeFCUMJqdcGBto3qmnOPzAXE5hP0lvWLpYLAg2O/fFs+Q6ON4bpAFFwfD1V9a6wXJTycDmOTJGwlkItKaFNvnXuNsDwXfFXwRHvQZTP7y8NRI6gh+Dx737+I6i8CzdAR1H8vhzsnpJHi23owiPVOfn0XB73xIczN8S1JHc3bduFWlcalLNut2e6HFdSUBo2vcnzkrB0BmtaDvsVv6DhnNMiGuvfhhYMo42/Wm28t/v7DWHDD14vVx0ElE/kH0qdpbCF3JkPfB5L6aERV9pgjmYaiW1kaL77fDg9/jgSnSXf9U7jKKfCCfGWNY+OnCGxI+n73RSlQHisQxW5laKuBDIUjFThgBirSjRJqOWPbPdOlRB84OUQJop4PbQLyD2paKx0QCV1Zfwx8R2CcW3dHvRRyuRkzNb23PX4YehAFUNq5hLUMaC4vRz3wGucPwBtwqAmTtO1uHrKd01BHCKs0JOMIWij+kcRQbWmYxkFs1Rc4Gw56Ljs8Vn6TF37DNe65r2nhrsxXFFKvr7UaVSeeVdLGluhi5AJEhcGErOyY9UNDTMDyG9W5r0NbF2f/RtaA4Hwdmm4DX1oqjTgfZImrUHyXGmnUQ7xhUuVRUHnBhndH4ydit0+wvHQ3Tu+Y5Ps7kNzvMxKtLm1zczE0pS0ePAn5FbE1SGk/fi5o2PLweJoC

    private val mApp: WeakReference<App?>?
    private var mClient: IOneDriveClient? = null
    private var mDeviceName: String?
    private val preferences: SharedPreferences
    private var mInitialising = false
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val service: OneDriveInterface

    override var isRegistered: Boolean = false

    override fun init(): Flow<Boolean> {
        debugLog("init")
        mInitialising = true
        authenticator.initialize(mApp!!.get()!!.activity!!, true)
        return authenticator.state
            .filter { it == AuthState.SignedIn || it == AuthState.Unknown }
            .map { it == AuthState.SignedIn }
            .take(1)
            .onEach { mInitialising = false }
            .catch { mInitialising = false }
    }

    override fun signOut(): Flow<Boolean> =
        authenticator.signOut()

    override val subscribers: Flow<List<String>>
        get() {
            debugLog("getSubscribers")
            return flow {
                //createSubscriberFolder()
                var mwFolder = service.getItemByPath(
                    authenticator.authHeader,
                    "/MoneyWallet"
                )
                if (mwFolder == null) {
                    mwFolder = service.createRootFolder(
                        authenticator.authHeader,
                        ru.alexeystarchikov.moneywallet.cloud.models.Item(
                            name = "MoneyWallet",
                            folder = ru.alexeystarchikov.moneywallet.cloud.models.Folder()
                        )
                    )
                }
                var syncFolder = service.getItemByPath(
                    authenticator.authHeader,
                    "/MoneyWallet/Synchronization"
                )
                if (syncFolder == null) {
                    syncFolder = service.createFolder(
                        authenticator.authHeader,
                        mwFolder.id!!,
                        ru.alexeystarchikov.moneywallet.cloud.models.Item(
                            name = "Synchronization",
                            folder = ru.alexeystarchikov.moneywallet.cloud.models.Folder()
                        )
                    )
                }
                val items = service.listChildren(
                    authenticator.authHeader,
                    syncFolder.id!!
                )
                emit(listOf("123"))//.value.map { it.name })
            }
        }

    override fun unregister(deviceName: String?, unRegisterListener: ((Boolean) -> Unit)) {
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

    override fun register(deviceName: String, registerListener: ((Boolean) -> Unit)) {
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

    override fun sendTransaction(
        subscriber: String,
        filename: String,
        content: ByteArray
    ): Completable {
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
    override fun getTransactions(subscriber: String): Observable<ByteArray> {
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

    override fun getQuota(): Flow<Quota> {
        return flow {
            val drive = service.getDrive(authenticator.authHeader)
            emit(drive.quota)
        }
    }

    @Suppress("DEPRECATION")
    override val isNetworkEnabled: Boolean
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

    override val isInitialized: Single<Boolean>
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
    override fun sendBackup(content: ByteArray?, filename: String?): Observable<Int> {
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
        scope.launch {
            authenticator.state.collect { }
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val authHeader = chain.request().header("AuthHeader") ?: ""
                val request = chain.request().newBuilder()
                    .removeHeader("AuthHeader")
                    .addHeader("Authorization", authHeader)
                    .build()

                val response = chain.proceed(request)
                if (!response.isSuccessful)
                    CrashesHelper.logError(response, "OneDriveClientWrapper.request")

                if (response.code == 404) {
                    return@addInterceptor okhttp3.Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(response.protocol)
                        .message(response.message)
                        .body(response.body)
                        .build()
                }

                return@addInterceptor response
            }
            .build()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
        val retrofit = Retrofit.Builder()
            .baseUrl("https://graph.microsoft.com/v1.0/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(OneDriveInterface::class.java)
    }
}
