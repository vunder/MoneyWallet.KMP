package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.DialogInterface
import android.widget.Toast
import androidx.annotation.StyleRes
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.AbstractCrashesListener
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.model.ErrorReport
import ru.alexeystarchikov.moneywallet.core.R
import ru.alexeystarchikov.moneywallet.helpers.AnalyticsHelper

object AnalyticsCenter {
    fun initialize(app: Application, appSecret: String, activityGetter: () -> Activity?) {
        // AppCenter
        Crashes.setListener(createCrashesListener(app.applicationContext, activityGetter))
        AppCenter.start(
            app,
            appSecret,
            Analytics::class.java,
            Crashes::class.java
        )
    }

    fun configure(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean,
        autoSend: Boolean
    ) {
        // AppCenter
        Analytics.setEnabled(analyticsEnabled)
        Crashes.setEnabled(crashReportsEnabled)
        configureAutoSend(context, autoSend)

        AnalyticsHelper.configureAnalytics(context, analyticsEnabled, crashReportsEnabled)
    }

    @SuppressLint("VisibleForTests")
    fun configureAutoSend(context: Context, value: Boolean) {
        if (value) {
            Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
        } else {
            context.getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit()
                .remove(Crashes.PREF_KEY_ALWAYS_SEND).apply()
        }
    }

    private fun createCrashesListener(
        context: Context,
        activityGetter: () -> Activity?
    ): AbstractCrashesListener =
        object : AbstractCrashesListener() {
            override fun shouldAwaitUserConfirmation(): Boolean {
                AlertDialog.Builder(activityGetter() ?: return true)
                    .setTitle(R.string.crash_confirmation_dialog_title)
                    .setMessage(R.string.crash_confirmation_dialog_message)
                    .setPositiveButton(R.string.crash_confirmation_dialog_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(context).edit()
                            .putBoolean("crash_reports_auto_send", false).apply()
                        Crashes.notifyUserConfirmation(Crashes.SEND)
                    }
                    .setNegativeButton(R.string.crash_confirmation_dialog_not_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(context).edit()
                            .putBoolean("crash_reports_auto_send", false).apply()
                        Crashes.notifyUserConfirmation(Crashes.DONT_SEND)
                    }
                    .setNeutralButton(R.string.crash_confirmation_dialog_always_send_button) { _: DialogInterface?, _: Int ->
                        PreferenceManager.getDefaultSharedPreferences(context).edit()
                            .putBoolean("crash_reports_auto_send", true).apply()
                        Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
                    }
                    .create()
                    .show()

                return true
            }

            override fun onBeforeSending(report: ErrorReport) =
                Toast.makeText(context, R.string.crash_before_sending, Toast.LENGTH_SHORT)
                    .show()

            override fun onSendingFailed(report: ErrorReport, e: Exception) =
                Toast.makeText(context, R.string.crash_sent_failed, Toast.LENGTH_SHORT)
                    .show()

            override fun onSendingSucceeded(report: ErrorReport) =
                Toast.makeText(
                    context,
                    context.getString(R.string.crash_sent_succeeded, report.id),
                    Toast.LENGTH_SHORT
                ).show()
        }
}
