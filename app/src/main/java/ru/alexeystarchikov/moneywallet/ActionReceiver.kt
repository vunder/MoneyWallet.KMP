package ru.alexeystarchikov.moneywallet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import javax.inject.Inject

@AndroidEntryPoint
class ActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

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
                .appendLine("App ${BuildConfig.VERSION_NAME}")
                .append("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                .append(if (preferenceAccessor.isProVersion) "Pro" else "(NoPro)")

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
                )
                putExtra(Intent.EXTRA_TEXT, messageBuilder.toString())
            }
            context?.startActivity(
                Intent.createChooser(emailIntent, "Send email...")
                    .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            intent.removeExtra(SUPPORT_REQUEST_ID)
        }

        if (!intent?.extras?.getString(SignInHandlerActivity.SCHEDULE_SYNC, "").isNullOrBlank()) {
            SynchronizationWorker.launchOnce(
                context!!,
                scheduleSyncState = intent?.extras?.getString(SignInHandlerActivity.SCHEDULE_SYNC)
                    ?: "",
                hideEmptyNotification = intent?.extras?.getBoolean(SynchronizationWorker.HIDE_EMPTY_NOTIFICATION)
                    ?: false,
                forceHideNotification = intent?.extras?.getBoolean(SynchronizationWorker.FORCE_HIDE_NOTIFICATION)
                    ?: false,
                forceJobType = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) ?: "",
                wifiOnly = intent?.extras?.getString(SynchronizationWorker.JOB_TYPE) == "auto"
                        && preferenceAccessor.autoSyncWifiOnly
            )
            intent?.removeExtra(SignInHandlerActivity.SCHEDULE_SYNC)
        }
    }

    companion object {
        const val SUPPORT_REQUEST_ID = "SupportRequest"
    }
}
