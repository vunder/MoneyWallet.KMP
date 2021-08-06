package ru.alexeystarchikov.moneywallet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import javax.inject.Inject

class SyncHandlerActivity : AppCompatActivity() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var cloudService: CloudService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (application as App).appComponent.inject(this)

        if (intent?.extras?.containsKey(NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(intent?.extras?.getInt(NOTIFICATION_ID) ?: -1)
        }

        if (intent?.extras?.getBoolean(SIGN_IN_ID, false) == true) {
            if (!msalWrapper.initialize(this, true)) {
                val msalChannel = Channel<AuthState>()
                val scope = CoroutineScope(Dispatchers.IO + Job())
                scope.launch {
                    var unknownCounter = 0
                    msalWrapper.state
                        .filter { state ->
                            if (state == AuthState.Unknown && unknownCounter == 0) {
                                // Skipping first Unknown as an  initial state
                                // Next one could be an error
                                ++unknownCounter
                                false
                            } else
                                state == AuthState.NeedToSignIn || state == AuthState.SignedIn
                        }
                        .collect { state ->
                            msalChannel.send(state)
                            this.cancel()
                        }
                }
                scope.launch {
                    if (msalChannel.receive() == AuthState.SignedIn) {
                        when (intent?.extras?.getString(ACTION_AFTER)) {
                            SYNC_NORMAL ->
                                SynchronizationWorker.launchOnce(
                                    this@SyncHandlerActivity,
                                    msalWrapper.userId,
                                    msalWrapper.authHeader
                                )
                            BACKUP ->
                                BackupWorker.launchOnce(
                                    this@SyncHandlerActivity,
                                    msalWrapper.authHeader
                                )
                        }
                        finish()
                    }
                }
            }
            intent?.removeExtra(SIGN_IN_ID)
        }

        if (intent?.extras?.containsKey(SUPPORT_REQUEST_ID) == true) {
            val messageBuilder = StringBuilder()
            when (intent?.extras?.getString(SUPPORT_REQUEST_ID)) {
                "BackgroundSync" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("Error while checking server license")
                        .appendLine("UserId=${intent?.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent?.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
                "LicenseInvalid" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("License was not approved")
                        .appendLine("UserId=${intent?.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent?.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
            }
            messageBuilder
                .appendLine("App ${BuildConfig.VERSION_NAME}")
                .append("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} ")
                .append(if (PreferencesHelper.isProVersion(this@SyncHandlerActivity)) "Pro" else "(NoPro)")

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                type = "plain/text"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
                )
                putExtra(Intent.EXTRA_TEXT, messageBuilder.toString())
            }
            startActivity(Intent.createChooser(emailIntent, "Send email..."))
            intent?.removeExtra(SUPPORT_REQUEST_ID)
            finish()
        }

        if (intent?.extras?.getBoolean(SHARED_DATA_SIGN_IN, false) == true) {
            CoroutineScope(Dispatchers.IO + Job()).launch {
                cloudService.signOut()
                if (cloudService.init()) {
                    val quota = cloudService.getQuota()
                    if (quota.remaining <= 10_000_000) {
                        //show insufficient space message
                        AlertDialog.Builder(this@SyncHandlerActivity)
                            .setTitle(R.string.onedrive_insufficient_space_title)
                            .setMessage(
                                getString(
                                    R.string.onedrive_insufficient_space_message,
                                    quota.remaining / 1024.0 / 1024.0
                                )
                            )
                            .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://onedrive.live.com/?v=managestorage")
                                    )
                                )
                                finish()
                            }
                            .show()
                    }
                }
            }
            intent?.removeExtra(SHARED_DATA_SIGN_IN)
        }

        if (!intent?.extras?.getString(SCHEDULE_SYNC, "").isNullOrBlank()) {
            SynchronizationWorker.launchOnce(
                this, scheduleSyncState = intent?.extras?.getString(
                    SCHEDULE_SYNC
                ) ?: ""
            )
            intent?.removeExtra(SCHEDULE_SYNC)
            finish()
        }
    }

    companion object {
        const val SIGN_IN_ID = "SIGN-IN"
        const val SCHEDULE_SYNC = "SCHEDULE_SYNC"
        const val SYNC_REPLACE_DATA_FROM_SERVER = "SYNC_REPLACE_DATA_FROM_SERVER"
        const val SYNC_NORMAL = "SYNC_NORMAL"
        const val SUPPORT_REQUEST_ID = "SupportRequest"
        const val SHARED_DATA_SIGN_IN = "SHARED_DATA_SIGN_IN"
        const val NOTIFICATION_ID = "NOTIFICATION_ID"
        const val ACTION_AFTER = "ACTION_AFTER"
        const val BACKUP = "BACKUP"
    }
}
