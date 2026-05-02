package ru.alexeystarchikov.moneywallet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker

class ActionReceiver : BroadcastReceiver(), KoinComponent {
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor by inject()

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.extras?.containsKey(SignInHandlerActivity.NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(context!!)
            notificationManager.cancel(
                intent.extras?.getInt(SignInHandlerActivity.NOTIFICATION_ID) ?: -1
            )
        }

        if (intent?.extras?.containsKey(SignInHandlerActivity.NOTIFICATION_GROUP) == true) {
            val notificationManager = NotificationManagerCompat.from(context!!)
            notificationManager.deleteNotificationChannelGroup(
                intent.extras!!.getString(SignInHandlerActivity.NOTIFICATION_GROUP)!!
            )
        }

        if (intent?.extras?.containsKey(SUPPORT_REQUEST_ID) == true) {
            val messageBuilder = StringBuilder(300)
            messageBuilder.appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
            when (intent.extras?.getString(SUPPORT_REQUEST_ID)) {
                "BackgroundSync" -> {
                    messageBuilder.appendLine("Error while checking server license")
                }

                "LicenseInvalid" -> {
                    messageBuilder.appendLine("License was not approved")
                }
            }
            messageBuilder
                .appendLine("UserId=${intent.extras?.getString("UserId", "")}")
            val error = intent.extras?.getString("Error", "") ?: ""
            if (error.isNotBlank())
                messageBuilder.appendLine(error)
            messageBuilder
                .appendLine()
                .appendLine("PUT YOUR TEXT HERE")
                .appendLine()
                .appendLine("App ${BuildKonfig.VERSION_NAME}")
                .append("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} ")
                .append("Platform ${getCurrentStore()} ")

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = "mailto:".toUri()
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    String.format("#MoneyWallet %s support request", BuildKonfig.VERSION_NAME)
                )
                putExtra(Intent.EXTRA_TEXT, messageBuilder.toString())
            }
            context?.startActivity(
                Intent.createChooser(emailIntent, "Send email...")
                    .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            intent.removeExtra(SUPPORT_REQUEST_ID)
        }

        if (!intent?.extras?.getString(SignInHandlerActivity.SCHEDULE_SYNC, "").isNullOrBlank()) {
            val syncState = intent.extras?.getString(SignInHandlerActivity.SCHEDULE_SYNC)
            CoroutineScope(Dispatchers.IO).launch {
                SynchronizationWorker.launchOnce(
                    context!!,
                    scheduleSyncState = syncState ?: "",
                    hideEmptyNotification = intent.extras?.getBoolean(SynchronizationWorker.HIDE_EMPTY_NOTIFICATION)
                        ?: false,
                    forceHideNotification = intent.extras?.getBoolean(SynchronizationWorker.FORCE_HIDE_NOTIFICATION)
                        ?: false,
                    forceJobType = intent.extras?.getString(SynchronizationWorker.JOB_TYPE) ?: "",
                    wifiOnly = intent.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                            && syncPreferenceAccessor.autoSyncWifiOnlyFlow.first()
                )
            }
            intent.removeExtra(SignInHandlerActivity.SCHEDULE_SYNC)
        }
    }

    companion object {
        const val SUPPORT_REQUEST_ID = "SupportRequest"
    }
}
