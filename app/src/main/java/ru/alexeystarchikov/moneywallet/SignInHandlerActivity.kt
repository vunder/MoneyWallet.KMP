package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.checkQuotaAndShowDialog
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import javax.inject.Inject
import javax.inject.Named

@AndroidEntryPoint
class SignInHandlerActivity : AppCompatActivity() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    @Named("GenericSync")
    lateinit var authWrapper: AuthLayerWrapper

    @Inject
    @Named("GenericCloudStorageAuthenticator")
    lateinit var backupAuthenticator: AuthLayerWrapper

    @Inject
    lateinit var cloudStorageFactory: CloudStorageFactory

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    authWrapper.wrapInitialize {
                        SynchronizationWorker.launchOnce(
                            this@SignInHandlerActivity,
                            authWrapper.userId,
                            authWrapper.authHeader,
                            hideEmptyNotification = intent?.extras?.getBoolean(SynchronizationWorker.HIDE_EMPTY_NOTIFICATION)
                                ?: false,
                            forceHideNotification = intent?.extras?.getBoolean(SynchronizationWorker.FORCE_HIDE_NOTIFICATION)
                                ?: false,
                            forceJobType = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE)
                                ?: "",
                            wifiOnly = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                                    && preferenceAccessor.autoSyncWifiOnly
                        )
                    }
                BACKUP ->
                    backupAuthenticator.wrapInitialize {
                        BackupWorker.launchOnce(
                            this@SignInHandlerActivity,
                            backupAuthenticator.authHeader
                        )
                    }
            }
            intent?.removeExtra(SIGN_IN_ID)
        }

        if (intent?.extras?.getBoolean(BACKUP_SIGN_IN, false) == true) {
            CoroutineScope(Dispatchers.IO + Job()).launch {
                backupAuthenticator.signOut()
                if (backupAuthenticator.initialize(this@SignInHandlerActivity, true)) {
                    val wrapper =  cloudStorageFactory.getStorage(backupAuthenticator.authHeader)
                    val quota = wrapper.getQuota()
                    quota.checkQuotaAndShowDialog(this@SignInHandlerActivity) { finish() }
                }
            }
            intent?.removeExtra(BACKUP_SIGN_IN)
        }
    }

    private fun AuthLayerWrapper.wrapInitialize(callback: () -> Unit) {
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
        const val BACKUP_SIGN_IN = "BACKUP_SIGN_IN"
        const val NOTIFICATION_ID = "NOTIFICATION_ID"
        const val NOTIFICATION_GROUP = "NOTIFICATION_GROUP"
        const val ACTION_AFTER = "ACTION_AFTER"
        const val BACKUP = "BACKUP"
    }
}
