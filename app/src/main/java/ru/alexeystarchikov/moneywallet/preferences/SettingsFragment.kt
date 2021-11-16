package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.snackbar.Snackbar
import com.mimetis.dotmim.sync.SyncResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.WorkerStorageRepository
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.lang.StringBuilder
import java.text.SimpleDateFormat
import java.util.*

class SettingsFragment : PreferenceFragmentCompat() {
    private var billingHelper: BillingHelper? = null
    private val simpleDateFormat = SimpleDateFormat.getDateTimeInstance(
        SimpleDateFormat.SHORT,
        SimpleDateFormat.SHORT,
        Locale.getDefault()
    )

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        (requireActivity().application as App).appComponent.inject(this)
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            findPreference<Preference>("shortcuts_preferences")?.isVisible = false
        }
        //Do not add "purchase" is case there is no info in options
        //It means that purchase history processing failed in the main activity
        val purchased = PreferencesHelper.proVersionStatus(requireContext())
        if (purchased != PreferencesHelper.PurchaseStatus.Purchased) {
            addPreferencesFromResource(R.xml.app_purchase)
            if (purchased == PreferencesHelper.PurchaseStatus.Unknown) {
                createBillingClient(false)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onResume() {
        super.onResume()
        activity?.setTitle(R.string.prefs_activity_title)

        val extras = activity?.intent?.extras
        if (extras?.containsKey("navigateTo") == true) {
            val destination = extras.getString("navigateTo", "")
            // Removing navigation key
            activity?.intent?.removeExtra("navigateTo")
            lifecycleScope.launch {
                delay(200)
                findPreference<Preference>(destination)?.performClick()
            }
        }

        SynchronizationWorker.getWorkInfosLiveData(requireContext())
            .observe(viewLifecycleOwner) { infoList ->
                val info = infoList.maxByOrNull { workInfo ->
                    workInfo.outputData.getLong(
                        WorkerStorageRepository.LAST_EXECUTED_TIME,
                        0
                    )
                } ?: return@observe

                var timeStamp = info.outputData.getLong(BasicCoroutineWorker.END_TIME, 0)
                if (timeStamp == 0L)
                    timeStamp =
                        info.outputData.getLong(WorkerStorageRepository.LAST_EXECUTED_TIME, 0)

                if (timeStamp == 0L) {
                    return@observe
                }

                val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                    timeInMillis = timeStamp
                }
                val syncResultString = info.outputData.getString(SynchronizationWorker.SYNC_RESULT)
                val totalChanges = if (!syncResultString.isNullOrBlank()) {
                    val syncResult = Json.decodeFromString<SyncResult>(syncResultString)
                    (syncResult.changesAppliedOnClient?.totalAppliedChanges ?: 0) +
                            (syncResult.changesAppliedOnServer?.totalAppliedChanges ?: 0)
                } else {
                    0
                }

                findPreference<Preference>("sync_preferences")?.let { preference ->
                    val summaryBuilder = StringBuilder(500)
                        .appendLine(
                            getString(
                                R.string.prefs_sync_summary_time,
                                DateUtils.getRelativeTimeSpanString(
                                    calendar.time.time,
                                    Calendar.getInstance(Locale.getDefault()).time.time,
                                    DateUtils.MINUTE_IN_MILLIS,
                                    DateUtils.FORMAT_ABBREV_ALL
                                )
//                                simpleDateFormat.format(calendar.time)
                            )
                        )
                    if (totalChanges > 0) {
                        summaryBuilder.appendLine(
                            getString(
                                R.string.prefs_sync_summary_changes,
                                totalChanges
                            )
                        )
                    } else if (!info.outputData.getBoolean(
                            WorkerStorageRepository.IS_SUCCESS,
                            false
                        )
                    ) {
                        summaryBuilder.appendLine(getString(R.string.prefs_sync_summary_error))
                    }
                    preference.summary = summaryBuilder.toString()
                }
            }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.title === getString(R.string.prefs_purchase)) {
            if (PreferencesHelper.isProVersion(requireContext())) {
                Snackbar.make(requireView(), "Already bought this", Snackbar.LENGTH_LONG).show()
            } else {
                createBillingClient(true)
                return true
            }
        } else if (preference.title === getString(R.string.prefs_shared_data)) {
            if (!PreferencesHelper.isProVersion(requireContext())) {
                AlertDialog.Builder(requireContext())
                    .setMessage(R.string.prefs_purchase_unlock_shared_data)
                    .setTitle(R.string.prefs_purchase_unlock_title)
                    .setPositiveButton(R.string.dialog_purchase) { _: DialogInterface?, _: Int ->
                        createBillingClient(
                            true
                        )
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
                return true
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper?.onActivityResult(requestCode, data)
    }

    private fun createBillingClient(purchase: Boolean) {
        findPreference<Preference>("purchase_pro_version")?.isEnabled = false
        billingHelper = BillingHelper(requireActivity()).apply {
            setOnPurchaseListener { purchased: Boolean ->
                context?.let { PreferencesHelper.fulfillProVersion(it, purchased) }
                findPreference<Preference>("purchase_pro_version")?.isVisible = !purchased
                findPreference<Preference>("purchase_pro_version")?.isEnabled = true
                billingHelper = null
            }
            if (purchase)
                purchaseProVersion()
            else
                checkPurchase()
        }
    }
}
