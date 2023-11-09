package ru.alexeystarchikov.moneywallet.appRate

import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AlertDialog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.util.Date

abstract class AppRateBase(
    protected val context: Context
) {
    private var installDate = 10
    private var launchTimes = 10
    private var remindInterval = 1

    fun setLaunchTimes(launchTimes: Int): AppRateBase {
        this.launchTimes = launchTimes
        return this
    }

    fun setInstallDays(installDate: Int): AppRateBase {
        this.installDate = installDate
        return this
    }

    fun setRemindInterval(remindInterval: Int): AppRateBase {
        this.remindInterval = remindInterval
        return this
    }

    fun clearSettingsParam(): AppRateBase {
        AppRatePreferenceHelper.setAgreeShowDialog(context, true)
        AppRatePreferenceHelper.clearSharedPreferences(context)
        return this
    }

    fun monitor() {
        if (AppRatePreferenceHelper.isFirstLaunch(context)) {
            AppRatePreferenceHelper.setInstallDate(context)
        }
        AppRatePreferenceHelper.setLaunchTimes(
            context,
            AppRatePreferenceHelper.getLaunchTimes(context) + 1
        )
    }

    private fun showRateDialog(activity: Activity) {
        if (!activity.isFinishing) {
            try {
                AlertDialog.Builder(activity)
                    .setTitle(R.string.rate_dialog_title)
                    .setMessage(R.string.rate_dialog_message)
                    .setPositiveButton(R.string.rate_dialog_ok) { _, _ ->
                        launchAppReview(activity)
                    }
                    .setNegativeButton(R.string.rate_dialog_no) { _, _ ->
                        AppRatePreferenceHelper.setAgreeShowDialog(
                            context,
                            false
                        )
                    }
                    .setNeutralButton(R.string.rate_dialog_cancel) { _, _ ->
                        AppRatePreferenceHelper.setRemindInterval(
                            context
                        )
                    }
                    .setCancelable(false)
                    .create()
                    .show()
            }
            catch (ex: Throwable)
            {
                val properties = mutableMapOf(
                    "activity" to activity.localClassName
                )
                CrashesHelper.logError(ex, "showRateDialog", properties)
            }
        }
    }

    protected open fun launchAppReview(activity: Activity) {}

    private fun shouldShowRateDialog(): Boolean {
        return AppRatePreferenceHelper.getIsAgreeShowDialog(context) &&
                isOverLaunchTimes &&
                isOverInstallDate &&
                isOverRemindDate
    }

    private val isOverLaunchTimes: Boolean
        get() = AppRatePreferenceHelper.getLaunchTimes(context) >= launchTimes
    private val isOverInstallDate: Boolean
        get() = isOverDate(AppRatePreferenceHelper.getInstallDate(context), installDate)
    private val isOverRemindDate: Boolean
        get() = isOverDate(AppRatePreferenceHelper.getRemindInterval(context), remindInterval)

    fun showRateDialogIfMeetsConditions(activity: Activity): Boolean {
        val isMeetsConditions = shouldShowRateDialog()
        if (isMeetsConditions) {
            showRateDialog(activity)
        }
        return isMeetsConditions
    }

    private fun isOverDate(targetDate: Long, threshold: Int): Boolean {
        return Date().time - targetDate >= threshold * 24 * 60 * 60 * 1000
    }
}
