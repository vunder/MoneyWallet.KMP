package ru.alexeystarchikov.moneywallet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.extras?.containsKey(SyncHandlerActivity.NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(context!!)
            notificationManager.cancel(intent.extras?.getInt(SyncHandlerActivity.NOTIFICATION_ID) ?: -1)
        }

        if (intent?.extras?.containsKey(SyncHandlerActivity.NOTIFICATION_GROUP) == true) {
            val notificationManager = NotificationManagerCompat.from(context!!)
            notificationManager.deleteNotificationChannelGroup(
                intent.extras!!.getString(SyncHandlerActivity.NOTIFICATION_GROUP)!!
            )
        }

        if (intent?.extras?.containsKey(SUPPORT_REQUEST_ID) == true) {
            val messageBuilder = StringBuilder(300)
            when (intent.extras?.getString(SUPPORT_REQUEST_ID)) {
                "BackgroundSync" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("Error while checking server license")
                        .appendLine("UserId=${intent.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
                "LicenseInvalid" -> {
                    messageBuilder
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("License was not approved")
                        .appendLine("UserId=${intent.extras?.getString("UserId", "")}")
                        .appendLine("Error: ${intent.extras?.getString("Error", "")}").appendLine()
                        .appendLine()
                }
            }
            messageBuilder
                .appendLine("App ${BuildConfig.VERSION_NAME}")
                .append("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} ")
                .append(if (PreferencesHelper.isProVersion(context!!)) "Pro" else "(NoPro)")

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                type = "plain/text"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
                )
                putExtra(Intent.EXTRA_TEXT, messageBuilder.toString())
            }
            context.startActivity(Intent.createChooser(emailIntent, "Send email..."))
            intent.removeExtra(SUPPORT_REQUEST_ID)
        }

        if (!intent?.extras?.getString(SyncHandlerActivity.SCHEDULE_SYNC, "").isNullOrBlank()) {
            SynchronizationWorker.launchOnce(
                context!!,
                scheduleSyncState = intent?.extras?.getString(SyncHandlerActivity.SCHEDULE_SYNC) ?: "",
                hideEmptyNotification = intent?.extras?.getBoolean(SynchronizationWorker.HIDE_EMPTY_NOTIFICATION)
                    ?: false,
                forceHideNotification = intent?.extras?.getBoolean(SynchronizationWorker.FORCE_HIDE_NOTIFICATION)
                    ?: false,
                forceJobType = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) ?: "",
                wifiOnly = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                        && PreferencesHelper.getAutoSyncWifiOnly(context)
            )
            intent?.removeExtra(SyncHandlerActivity.SCHEDULE_SYNC)
        }
    }

    companion object {
        const val SUPPORT_REQUEST_ID = "SupportRequest"
    }
}
