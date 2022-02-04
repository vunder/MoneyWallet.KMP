package ru.alexeystarchikov.moneywallet.cloud

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.preference.PreferenceManager
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import ru.alexeystarchikov.moneywallet.cloud.models.Quota
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.lang.ref.WeakReference
import java.util.*
import javax.inject.Inject
import javax.inject.Named

class CloudServiceWrapper(
    app: App
) : CloudService {
    @Inject
    @Named("OneDrive")
    lateinit var authenticator: MSALWrapper

    private val mApp: WeakReference<App?>?
    private var mDeviceName: String?
    private val preferences: SharedPreferences
    private var mInitialising = false
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val wrapper = OneDriveApiWrapper()
    private val registerMutex = Mutex()

    override var isRegistered: Boolean = false

    override suspend fun init(): Boolean {
        if (mApp?.get()?.activity == null)
            return false

        mInitialising = true
        val channel = Channel<Boolean>()
        authenticator.initialize(mApp.get()!!.activity!!, true)
        scope.launch {
            authenticator.state
                .filter { it.isDeterministic() }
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
        return items
            .filter { it.file == null }
            .map { it.name }
    }

    override suspend fun unregister(deviceName: String): Boolean {
        registerMutex.lock()
        try {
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
        } finally {
            registerMutex.unlock()
        }
    }

    private suspend fun doRegister(deviceName: String): Boolean {
        registerMutex.lock()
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
        } finally {
            registerMutex.unlock()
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
                val useWiFi = PreferenceManager.getDefaultSharedPreferences(mApp.get()!!.activity!!)
                    ?.getBoolean("sync_use_wifi_only", false) ?: false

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

    init {
        mApp = WeakReference(app)
        app.appComponent.inject(this)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(app.activity!!)
        preferences =
            app.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (sharedPreferences.contains(CloudServiceWrapper::class.java.name + FIELD_DEVICE_NAME)) {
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
                .remove(CloudServiceWrapper::class.java.name + "." + FIELD_DEVICE_NAME)
                .remove(CloudServiceWrapper::class.java.name + "." + FIELD_REGISTERED)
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
        private val PREFERENCES_NAME = CloudServiceWrapper::class.java.name
        private const val FIELD_DEVICE_NAME = "DeviceName"
        private const val FIELD_REGISTERED = "Registered"
    }
}
