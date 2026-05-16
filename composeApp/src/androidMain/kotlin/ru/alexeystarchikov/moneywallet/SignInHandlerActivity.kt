package ru.alexeystarchikov.moneywallet

import android.app.ComponentCaller
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import org.koin.android.ext.android.inject
import org.koin.core.qualifier.named
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.QUOTA_LIMIT
import ru.alexeystarchikov.moneywallet.cloud.checkQuotaAndShowDialog
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AppleCallbackEvent
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlin.time.Duration.Companion.seconds

class SignInHandlerActivity : AppCompatActivity() {
    private val authWrapper: AuthLayerWrapper by inject(named("GenericSync"))
    private val backupAuthenticator: AuthLayerWrapper by inject(named("GenericCloudStorageAuthenticator"))
    private val backupBackgroundJob: BackupBackgroundJob by inject()
    private val cloudStorageFactory: CloudStorageFactory by inject()
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.extras?.containsKey(NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(intent?.extras?.getInt(NOTIFICATION_ID) ?: -1)
            intent?.removeExtra(NOTIFICATION_ID)
        }

        if (intent?.extras?.containsKey(NOTIFICATION_GROUP) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.deleteNotificationChannelGroup(
                intent.extras!!.getString(NOTIFICATION_GROUP)!!
            )
            intent?.removeExtra(NOTIFICATION_GROUP)
        }

        if (intent?.extras?.getBoolean(SIGN_IN_ID, false) == true) {
            CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
                when (intent?.extras?.getString(ACTION_AFTER)) {
                    SYNC_NORMAL ->
                        wrapInitialize(authWrapper) {
                            SynchronizationWorker.launchOnce(
                                this@SignInHandlerActivity,
                                authWrapper.userId,
                                authWrapper.authHeader,
                                hideEmptyNotification = intent?.extras?.getBoolean(
                                    SynchronizationWorker.HIDE_EMPTY_NOTIFICATION
                                )
                                    ?: false,
                                forceHideNotification = intent?.extras?.getBoolean(
                                    SynchronizationWorker.FORCE_HIDE_NOTIFICATION
                                )
                                    ?: false,
                                forceJobType = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE)
                                    ?: "",
                                wifiOnly = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                                        && syncPreferenceAccessor.autoSyncWifiOnlyFlow.first()
                            )
                        }
                }
            }
        }

        if (intent?.extras?.getBoolean(BACKUP_SIGN_IN, false) == true) {
            CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
                wrapInitialize(backupAuthenticator) {
                    val wrapper = cloudStorageFactory.getStorage(backupAuthenticator.authHeader)
                    val quota = wrapper.getQuota()
                    if (quota.remaining >= QUOTA_LIMIT) {
                        Log.d("", "launching backup with ${backupAuthenticator.authHeader}")
                        backupBackgroundJob.launchOnce(backupAuthenticator.authHeader)
                    }
                    quota.checkQuotaAndShowDialog(this@SignInHandlerActivity) { finish() }
                }
            }
        } else {
            intent.data?.let { processUri(it) }
        }
    }

    override fun onNewIntent(intent: Intent, caller: ComponentCaller) {
        super.onNewIntent(intent, caller)
        intent.data?.let { processUri(it) }
    }

    private suspend fun wrapInitialize(wrapper: AuthLayerWrapper, callback: suspend () -> Unit) {
        if (!wrapper.initialize(true)) {
            Log.d("", "starting sign-in scope")
            val channel = Channel<AuthState>()
            val job = Job()
            val scope = CoroutineScope(Dispatchers.IO + job)
            scope.launch {
                wrapper.state
                    .onEach { Log.d("", "wrapper.state=$it") }
                    .filter { it.isDeterministic() }
                    .collect { state ->
                        channel.send(state)
                        Log.d("", "cancelling collect")
                        cancel()
                    }
            }
            scope.launch {
                Log.d("", "receiving state in channel")
                if (channel.receive() == AuthState.SignedIn) {
                    Log.d("", "calling callback")
                    callback()
                    Log.d("", "stopping scope by cancelling")
                    scope.cancel()
                }
            }
            scope.launch {
                delay(60.seconds)
                Log.d("", "cancelling await due to timeout")
                scope.cancel()
            }
            Log.d("", "starting to wait for sign-in to complete...")
            try {
                job.join()
            } catch (e: Throwable) {
                Log.d("", "error job wait - ${e.message}")
            }
            Log.d("", "sign-in to completed!")
        } else {
            callback()
        }
        Log.d("", "finishing activity")
        finish()
    }

    private fun processUri(uri: Uri) {
        if (uri.host == "yandex.oauth" && uri.scheme == "yauth") {
            val code = uri.getQueryParameter("code")
            val jwt = uri.getQueryParameter("jwt")
            Log.d("", "Received $code")
            GlobalBus.post(YALWrapperImpl.YALEvent(code ?: "", jwt.toBoolean()), retain = false)
            packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(launchIntent)
            }
            finish()
        } else if (uri.scheme == "apple-auth" && uri.host == "apple-callback") {
            val code = uri.getQueryParameter("code") ?: ""
            val state = uri.getQueryParameter("state") ?: ""
            GlobalBus.post(AppleCallbackEvent(code, state), retain = false)
            packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(launchIntent)
            }
            finish()
        }
    }

    companion object {
        const val SIGN_IN_ID = "SIGN-IN"
        const val SCHEDULE_SYNC = "SCHEDULE_SYNC"
        const val SYNC_REPLACE_DATA_FROM_SERVER = "SYNC_REPLACE_DATA_FROM_SERVER"
        const val SYNC_NORMAL = "SYNC_NORMAL"
        const val BACKUP_SIGN_IN = "BACKUP_SIGN_IN"
        const val NOTIFICATION_ID = "NOTIFICATION_ID"
        const val NOTIFICATION_GROUP = "NOTIFICATION_GROUP"
        const val ACTION_AFTER = "ACTION_AFTER"
    }
}
