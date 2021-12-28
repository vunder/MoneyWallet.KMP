package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.cloud.checkQuotaAndShowDialog
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import javax.inject.Inject
import javax.inject.Named

class SignInHandlerActivity : AppCompatActivity() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    @Inject
    @Named("Sync")
    lateinit var msalWrapper: MSALWrapper

    @Inject
    @Named("OneDrive")
    lateinit var oneDriveAuth: MSALWrapper

    @Inject
    lateinit var cloudService: CloudService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (application as App).appComponent.inject(this)

        if (intent?.extras?.containsKey(NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(intent?.extras?.getInt(NOTIFICATION_ID) ?: -1)
        }

        if (intent?.extras?.containsKey(NOTIFICATION_GROUP) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.deleteNotificationChannelGroup(
                intent.extras!!.getString(NOTIFICATION_GROUP)!!
            )
        }

        if (intent?.extras?.getBoolean(SIGN_IN_ID, false) == true) {
            when (intent?.extras?.getString(ACTION_AFTER)) {
                SYNC_NORMAL ->
                    msalWrapper.wrapInitialize {
                        SynchronizationWorker.launchOnce(
                            this@SignInHandlerActivity,
                            msalWrapper.userId,
                            msalWrapper.authHeader,
                            hideEmptyNotification = intent?.extras?.getBoolean(SynchronizationWorker.HIDE_EMPTY_NOTIFICATION)
                                ?: false,
                            forceHideNotification = intent?.extras?.getBoolean(SynchronizationWorker.FORCE_HIDE_NOTIFICATION)
                                ?: false,
                            forceJobType = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE)
                                ?: "",
                            wifiOnly = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                                    && PreferencesHelper.getAutoSyncWifiOnly(this)
                        )
                    }
                BACKUP ->
                    oneDriveAuth.wrapInitialize {
                        BackupWorker.launchOnce(
                            this@SignInHandlerActivity,
                            oneDriveAuth.authHeader
                        )
                    }
            }
            intent?.removeExtra(SIGN_IN_ID)
        }

        if (intent?.extras?.getBoolean(SHARED_DATA_SIGN_IN, false) == true) {
            CoroutineScope(Dispatchers.IO + Job()).launch {
                cloudService.signOut()
                if (cloudService.init()) {
                    val quota = cloudService.getQuota()
                    quota.checkQuotaAndShowDialog(this@SignInHandlerActivity) { finish() }
                }
            }
            intent?.removeExtra(SHARED_DATA_SIGN_IN)
        }
    }

    private fun MSALWrapper.wrapInitialize(callback: () -> Unit) {
        if (!this.initialize(this@SignInHandlerActivity, true)) {
            val channel = Channel<AuthState>()
            val scope = CoroutineScope(Dispatchers.IO + Job())
            scope.launch {
                this@wrapInitialize.state
                    .filter { it.isDeterministic() }
                    .collect { state ->
                        channel.send(state)
                        this.cancel()
                    }
            }
            scope.launch {
                if (channel.receive() == AuthState.SignedIn) {
                    callback()
                }
            }
        }
        this@SignInHandlerActivity.finish()
    }

    companion object {
        const val SIGN_IN_ID = "SIGN-IN"
        const val SCHEDULE_SYNC = "SCHEDULE_SYNC"
        const val SYNC_REPLACE_DATA_FROM_SERVER = "SYNC_REPLACE_DATA_FROM_SERVER"
        const val SYNC_NORMAL = "SYNC_NORMAL"
        const val SHARED_DATA_SIGN_IN = "SHARED_DATA_SIGN_IN"
        const val NOTIFICATION_ID = "NOTIFICATION_ID"
        const val NOTIFICATION_GROUP = "NOTIFICATION_GROUP"
        const val ACTION_AFTER = "ACTION_AFTER"
        const val BACKUP = "BACKUP"
    }
}
