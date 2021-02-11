package ru.alexeystarchikov.moneywallet.appRate

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.review.testing.FakeReviewManager
import ru.alexeystarchikov.moneywallet.R
import java.util.*

class AppRate private constructor(context: Context) {
    private val context: Context = context.applicationContext
    private var installDate = 10
    private var launchTimes = 10
    private var remindInterval = 1
    var isDebug = false
        private set

    fun setLaunchTimes(launchTimes: Int): AppRate {
        this.launchTimes = launchTimes
        return this
    }

    fun setInstallDays(installDate: Int): AppRate {
        this.installDate = installDate
        return this
    }

    fun setRemindInterval(remindInterval: Int): AppRate {
        this.remindInterval = remindInterval
        return this
    }

    fun clearSettingsParam(): AppRate {
        PreferenceHelper.setAgreeShowDialog(context, true)
        PreferenceHelper.clearSharedPreferences(context)
        return this
    }

    fun monitor() {
        if (PreferenceHelper.isFirstLaunch(context)) {
            PreferenceHelper.setInstallDate(context)
        }
        PreferenceHelper.setLaunchTimes(context, PreferenceHelper.getLaunchTimes(context) + 1)
    }

    fun showRateDialog(activity: Activity) {
        if (!activity.isFinishing) {
            AlertDialog.Builder(activity)
                    .setTitle(R.string.rate_dialog_title)
                    .setMessage(R.string.rate_dialog_message)
                    .setPositiveButton(R.string.rate_dialog_ok) { _, _ ->
                        val manager = FakeReviewManager(activity)// ReviewManagerFactory.create(activity)
                        val reviewRequest = manager.requestReviewFlow()
                        reviewRequest.addOnCompleteListener { request ->
                            if (request.isSuccessful) {
                                // We got the ReviewInfo object
                                val reviewInfo = request.result
                                reviewInfo.let {
                                    val flow = manager.launchReviewFlow(activity, it)
                                    flow.addOnFailureListener{
                                        PreferenceHelper.setRemindInterval(context)
                                    }
                                    flow.addOnCompleteListener {
                                        //Irrespective of the result, the app flow should continue
                                        //PreferenceHelper.setAgreeShowDialog(context, false)
                                    }
                                }
                            } else {
                                // There was some problem, continue regardless of the result.
                                PreferenceHelper.setRemindInterval(context)
                            }
                        }
                    }
                    .setNegativeButton(R.string.rate_dialog_no) { _, _ -> PreferenceHelper.setAgreeShowDialog(context, false) }
                    .setNeutralButton(R.string.rate_dialog_cancel) { _, _ -> PreferenceHelper.setRemindInterval(context) }
                    .setCancelable(false)
                    .create()
                    .show()
        }
    }

    fun shouldShowRateDialog(): Boolean {
        return PreferenceHelper.getIsAgreeShowDialog(context) &&
                isOverLaunchTimes &&
                isOverInstallDate &&
                isOverRemindDate
    }

    private val isOverLaunchTimes: Boolean
        get() = PreferenceHelper.getLaunchTimes(context) >= launchTimes
    private val isOverInstallDate: Boolean
        get() = isOverDate(PreferenceHelper.getInstallDate(context), installDate)
    private val isOverRemindDate: Boolean
        get() = isOverDate(PreferenceHelper.getRemindInterval(context), remindInterval)

    fun setDebug(isDebug: Boolean): AppRate {
        this.isDebug = isDebug
        return this
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        private lateinit var singleton: AppRate

        fun with(context: Context): AppRate {
            if (!::singleton.isInitialized) {
                synchronized(AppRate::class.java) {
                    if (!::singleton.isInitialized) {
                        singleton = AppRate(context)
                    }
                }
            }
            return singleton
        }

        fun showRateDialogIfMeetsConditions(activity: Activity): Boolean {
            val isMeetsConditions = singleton.isDebug || singleton.shouldShowRateDialog()
            if (isMeetsConditions) {
                singleton.showRateDialog(activity)
            }
            return isMeetsConditions
        }

        private fun isOverDate(targetDate: Long, threshold: Int): Boolean {
            return Date().time - targetDate >= threshold * 24 * 60 * 60 * 1000
        }
    }
}
