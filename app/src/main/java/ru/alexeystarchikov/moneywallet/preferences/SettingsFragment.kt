package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : PreferenceFragmentCompat() {
    @Inject
    lateinit var wdb: WorkDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private var billingHelper: BillingHelper? = null

    fun onNewIntent(intent: Intent?) = billingHelper?.onNewIntent(intent)

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            findPreference<Preference>("shortcuts_preferences")?.isVisible = false
        }
        //Do not add "purchase" is case there is no info in options
        //It means that purchase history processing failed in the main activity
        if (preferenceAccessor.extendedPreferences) {
            val purchased = PreferencesHelper.proVersionStatus(requireContext())
            if (purchased != PurchaseStatus.Purchased) {
                addPreferencesFromResource(R.xml.app_purchase)
                if (purchased == PurchaseStatus.Unknown) {
                    createBillingClient(false)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                wdb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
                    .filterNotNull()
                    .filter { PreferencesHelper.getSyncEnabled(requireContext()) }
                    .collect { work ->
                        wdb.worklogDao.get(work.id)
                            .collect { log ->
                                val syncResultLog =
                                    log.firstOrNull { x -> x.name == "SyncResult.finish" }
                                val syncResultString = syncResultLog?.value

                                val totalChanges = if (!syncResultString.isNullOrBlank()) {
                                    val syncResult =
                                        Json.decodeFromString<SyncResult>(syncResultString)
                                    (syncResult.changesAppliedOnClient?.totalAppliedChanges ?: 0) +
                                            (syncResult.changesAppliedOnServer?.totalAppliedChanges
                                                ?: 0)
                                } else {
                                    0
                                }

                                findPreference<Preference>("sync_preferences")?.let { preference ->
                                    val summaryBuilder = StringBuilder(500)
                                        .appendLine(
                                            getString(
                                                R.string.prefs_sync_summary_time,
                                                DateUtils.getRelativeTimeSpanString(
                                                    work.startDate.time,
                                                    Calendar.getInstance(Locale.getDefault()).time.time,
                                                    DateUtils.MINUTE_IN_MILLIS,
                                                    DateUtils.FORMAT_ABBREV_ALL
                                                )
                                            )
                                        )
                                    if (totalChanges > 0) {
                                        summaryBuilder.appendLine(
                                            getString(
                                                R.string.prefs_sync_summary_changes,
                                                totalChanges
                                            )
                                        )
                                    } else if (work.status == Status.Failure) {
                                        summaryBuilder.appendLine(getString(R.string.prefs_sync_summary_error))
                                    }
                                    preference.summary = summaryBuilder.toString()
                                }
                            }
                    }
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onResume() {
        super.onResume()

        activity?.setTitle(R.string.prefs_activity_title)

        findPreference<Preference>("notifications_preferences")?.isVisible =
            PreferenceManager.getDefaultSharedPreferences(requireContext())
                .getBoolean("application_extended_preferences", false)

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
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.title === getString(R.string.prefs_purchase)) {
            if (preferenceAccessor.isProVersion) {
                Snackbar.make(requireView(), "Already bought this", Snackbar.LENGTH_LONG).show()
            } else {
                createBillingClient(true)
                return true
            }
        } else if (preference.title === getString(R.string.prefs_shared_data)) {
            if (!preferenceAccessor.isProVersion) {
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
            setOnPurchaseListener { purchased ->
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
