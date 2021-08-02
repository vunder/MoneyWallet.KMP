package ru.alexeystarchikov.moneywallet.cloud

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.preference.PreferenceManager
import com.google.gson.GsonBuilder
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import com.onedrive.sdk.core.ClientException
import com.onedrive.sdk.core.OneDriveErrorCodes
import com.onedrive.sdk.http.OneDriveServiceException
import com.onedrive.sdk.extensions.*
import io.reactivex.rxjava3.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.cloud.models.Quota
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.lang.ref.WeakReference
import java.util.*
import javax.inject.Inject
import kotlin.math.min

class OneDriveClientWrapper(
    app: App
) : OneDriveService {
//    ### 1
//    GET https://graph.microsoft.com/v1.0/drive/items/7DAD8155E739BA4C!203034/children
//    Authorization: Bearer EwCQA8l6BAAU6k7+XVQzkGyMv7VHB/h4cHbJYRAAAXIly2B/PbYu2ue+4ze/6IgCeaHWJFs7x5i9IBU8uKidFvObb8cbkUHECqrniTXxTq3vEDvhpV9D8+8jTz/87a/VgyXcshZEEE97gz9sYFD8xZrOSRSQWLFI1P3Hy9kUKLVHVBoLwNawcrnAXP0HfLJxX/7VPHZkqi+tNhlSOGvd86RxOgTsKwD+ouExAU8gwoQNw1ym7d5ckxkWqSCAPSClKt0occZ0YTIaoD0tLzg8IQepsIdTYT7D5TrCW7W+ExFte/g8vk9VXdLOYqn4sewJJC+KUI9vywSKcnf/OnS2imhSvfjeyGAap18YCLUQaiDJYAbMdx/9E4V87qDCd6UDZgAACAlXBNnoStA1YAKw83/kRR/ygkCOXG1h6aaEWrx3xUZD9MO6wz3GMhdxt7vnwV1OOxXC9f6mPWiUADcTSJl5znh9HTUGTBaO1iUcQ2KkFkDpitTxiKkpEgaSOeCRcHS+88mRx+KTkOiTDk3mpeFCUMJqdcGBto3qmnOPzAXE5hP0lvWLpYLAg2O/fFs+Q6ON4bpAFFwfD1V9a6wXJTycDmOTJGwlkItKaFNvnXuNsDwXfFXwRHvQZTP7y8NRI6gh+Dx737+I6i8CzdAR1H8vhzsnpJHi23owiPVOfn0XB73xIczN8S1JHc3bduFWlcalLNut2e6HFdSUBo2vcnzkrB0BmtaDvsVv6DhnNMiGuvfhhYMo42/Wm28t/v7DWHDD14vVx0ElE/kH0qdpbCF3JkPfB5L6aERV9pgjmYaiW1kaL77fDg9/jgSnSXf9U7jKKfCCfGWNY+OnCGxI+n73RSlQHisQxW5laKuBDIUjFThgBirSjRJqOWPbPdOlRB84OUQJop4PbQLyD2paKx0QCV1Zfwx8R2CcW3dHvRRyuRkzNb23PX4YehAFUNq5hLUMaC4vRz3wGucPwBtwqAmTtO1uHrKd01BHCKs0JOMIWij+kcRQbWmYxkFs1Rc4Gw56Ljs8Vn6TF37DNe65r2nhrsxXFFKvr7UaVSeeVdLGluhi5AJEhcGErOyY9UNDTMDyG9W5r0NbF2f/RtaA4Hwdmm4DX1oqjTgfZImrUHyXGmnUQ7xhUuVRUHnBhndH4ydit0+wvHQ3Tu+Y5Ps7kNzvMxKtLm1zczE0pS0ePAn5FbE1SGk/fi5o2PLweJoC
//
//    ### 2
//    GET https://graph.microsoft.com/v1.0/drive/root:/MoneyWallet
//    Authorization: Bearer EwCQA8l6BAAU6k7+XVQzkGyMv7VHB/h4cHbJYRAAAXIly2B/PbYu2ue+4ze/6IgCeaHWJFs7x5i9IBU8uKidFvObb8cbkUHECqrniTXxTq3vEDvhpV9D8+8jTz/87a/VgyXcshZEEE97gz9sYFD8xZrOSRSQWLFI1P3Hy9kUKLVHVBoLwNawcrnAXP0HfLJxX/7VPHZkqi+tNhlSOGvd86RxOgTsKwD+ouExAU8gwoQNw1ym7d5ckxkWqSCAPSClKt0occZ0YTIaoD0tLzg8IQepsIdTYT7D5TrCW7W+ExFte/g8vk9VXdLOYqn4sewJJC+KUI9vywSKcnf/OnS2imhSvfjeyGAap18YCLUQaiDJYAbMdx/9E4V87qDCd6UDZgAACAlXBNnoStA1YAKw83/kRR/ygkCOXG1h6aaEWrx3xUZD9MO6wz3GMhdxt7vnwV1OOxXC9f6mPWiUADcTSJl5znh9HTUGTBaO1iUcQ2KkFkDpitTxiKkpEgaSOeCRcHS+88mRx+KTkOiTDk3mpeFCUMJqdcGBto3qmnOPzAXE5hP0lvWLpYLAg2O/fFs+Q6ON4bpAFFwfD1V9a6wXJTycDmOTJGwlkItKaFNvnXuNsDwXfFXwRHvQZTP7y8NRI6gh+Dx737+I6i8CzdAR1H8vhzsnpJHi23owiPVOfn0XB73xIczN8S1JHc3bduFWlcalLNut2e6HFdSUBo2vcnzkrB0BmtaDvsVv6DhnNMiGuvfhhYMo42/Wm28t/v7DWHDD14vVx0ElE/kH0qdpbCF3JkPfB5L6aERV9pgjmYaiW1kaL77fDg9/jgSnSXf9U7jKKfCCfGWNY+OnCGxI+n73RSlQHisQxW5laKuBDIUjFThgBirSjRJqOWPbPdOlRB84OUQJop4PbQLyD2paKx0QCV1Zfwx8R2CcW3dHvRRyuRkzNb23PX4YehAFUNq5hLUMaC4vRz3wGucPwBtwqAmTtO1uHrKd01BHCKs0JOMIWij+kcRQbWmYxkFs1Rc4Gw56Ljs8Vn6TF37DNe65r2nhrsxXFFKvr7UaVSeeVdLGluhi5AJEhcGErOyY9UNDTMDyG9W5r0NbF2f/RtaA4Hwdmm4DX1oqjTgfZImrUHyXGmnUQ7xhUuVRUHnBhndH4ydit0+wvHQ3Tu+Y5Ps7kNzvMxKtLm1zczE0pS0ePAn5FbE1SGk/fi5o2PLweJoC

    @Inject
    lateinit var authenticator: OneDriveAuthenticator

    private val mApp: WeakReference<App?>?
    private var mDeviceName: String?
    private val preferences: SharedPreferences
    private var mInitialising = false
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val wrapper = OneDriveApiWrapper()

    override var isRegistered: Boolean = false

    override suspend fun init(): Boolean {
        mInitialising = true
        val channel = Channel<Boolean>()
        authenticator.initialize(mApp!!.get()!!.activity!!, true)
        scope.launch {
            authenticator.state
                .filter { it == AuthState.SignedIn || it == AuthState.Unknown }
                .map { it == AuthState.SignedIn }
                .take(1)
                .onEach { mInitialising = false }
                .catch {
                    mInitialising = false
                    channel.send(false)
                }
                .collect { channel.send(it) }
        }
        return channel.receive()
    }

    override suspend fun signOut(): Boolean {
        val channel = Channel<Boolean>()
        scope.launch {
            authenticator.signOut().collect {
                channel.send(it)
            }
        }
        return channel.receive()
    }

    override suspend fun getSubscribers(): List<String> {
        val syncFolder = getOrCreateSyncFolder()

        val items = wrapper.listChildren(syncFolder.id)
        return items.map { it.name }
    }

    override suspend fun unregister(deviceName: String): Boolean {
        val syncFolder = getOrCreateSyncFolder()

        return wrapper.listChildren(syncFolder.id).firstOrNull { it.name == deviceName }?.let {
            if (wrapper.deleteItem(it.id)) {
                isRegistered = false
                preferences
                    .edit()
                    .putBoolean(FIELD_REGISTERED, isRegistered)
                    .apply()
                true
            } else {
                false
            }
        } ?: run {
            isRegistered = false
            preferences
                .edit()
                .putBoolean(FIELD_REGISTERED, isRegistered)
                .apply()
            true
        }
    }

    private suspend fun doRegister(deviceName: String): Boolean {
        try {
            val folder = getOrCreateSubscriberFolder(deviceName)

            return if (folder.id.isNotBlank()) {
                mDeviceName = deviceName
                isRegistered = true
                preferences
                    .edit()
                    .putString(FIELD_DEVICE_NAME, mDeviceName)
                    .putBoolean(FIELD_REGISTERED, isRegistered)
                    .apply()
                true
            } else {
                false
            }
        } catch (error: Throwable) {
            CrashesHelper.logError(error, "doRegister")
            return false
        }
    }

    override suspend fun register(deviceName: String): Boolean {
        return if (isRegistered && mDeviceName != deviceName) {
            unregister(mDeviceName!!) && doRegister(deviceName)
        } else {
            doRegister(deviceName)
        }
    }

    private suspend fun getOrCreateSubscriberFolder(subscriber: String): ru.alexeystarchikov.moneywallet.cloud.models.Item {
        val path = "/MoneyWallet/Synchronization/$subscriber"

        return wrapper.getItemByPath(path)
            ?: run {
                val syncFolder = getOrCreateSyncFolder()
                wrapper.createFolder(syncFolder.id, subscriber)
            }
    }

    private suspend fun getOrCreateSyncFolder(): ru.alexeystarchikov.moneywallet.cloud.models.Item {
        val path = "/MoneyWallet/Synchronization"
        return wrapper.getItemByPath(path)
            ?: run {
                val mwFolder = wrapper.getItemByPath("/MoneyWallet")
                    ?: wrapper.createRootFolder("MoneyWallet")
                wrapper.createFolder(mwFolder.id, "Synchronization")
            }
    }

    override suspend fun sendTransaction(
        subscriber: String,
        filename: String,
        content: String
    ) {
        val folder = getOrCreateSubscriberFolder(subscriber)
        wrapper.upload(folder.id, filename, content)
    }

    //    @SuppressWarnings("unchecked")
    override fun getTransactions(subscriber: String): Flow<ByteArray> =
        flow {
            val folder = getOrCreateSubscriberFolder(subscriber)
            val items = wrapper.listChildren(folder.id)
            items.forEach { item ->
                val content = wrapper.getContent(item.id)
                if (content != null && content.isNotEmpty()) {
                    if (wrapper.deleteItem(item.id))
                        emit(content)
                    else
                        return@flow
                }
            }
        }

    override suspend fun getQuota(): Quota =
        wrapper.getQuota()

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

    override fun sendBackup(content: ByteArray, filename: String): Flow<Int> {
        return flow {
            emit(0)
            val folder = wrapper.getItemByPath("/MoneyWallet/Backup")
                ?: run {
                    val mvFolder = wrapper.getItemByPath("/MoneyWallet")
                        ?: wrapper.createRootFolder("MoneyWallet")
                    wrapper.createFolder(mvFolder.id, "Backup")
                }
            val session = wrapper.createUploadSession("/MoneyWallet/Backup", filename)
            var position = 0
            while (position < content.size) {
                val length = min(SESSION_PART_SIZE, content.size - position)
                val progress = wrapper.uploadBytesToSession(
                    session.uploadUrl,
                    content,
                    position,
                    length
                )
                debugLog("Progress: ${progress.nextExpectedRanges.joinToString(",")}")
                emit((position * 100.0 / content.size).toInt())
                position += SESSION_PART_SIZE
            }
            emit(100)
        }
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

    init {
        mApp = WeakReference(app)
        app.appComponent.inject(this)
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
            authenticator.state
                .filter { it == AuthState.SignedIn }
                .collect {
                    wrapper.authHeader = authenticator.authHeader
                }
        }
    }

    companion object {
        private val PREFERENCES_NAME = OneDriveClientWrapper::class.java.name
        private const val FIELD_DEVICE_NAME = "DeviceName"
        private const val FIELD_REGISTERED = "Registered"
        private const val SESSION_PART_SIZE = 327680

        private fun debugLog(message: String) {
            Log.d(
                OneDriveClientWrapper::class.java.simpleName,
                "Thread " + Thread.currentThread().name + ": " + message
            )
        }
    }
}
