package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.content.Intent
import android.graphics.drawable.AnimatedVectorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreference
import androidx.work.WorkInfo
import com.google.android.material.snackbar.Snackbar
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.max

@AndroidEntryPoint
class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    private var hasLicense: Boolean = false
    private var licenseData: LicenseStatusResponse? = null
    private var subscriptionHelper: SubscriptionHelper? = null

    @Inject
    @Named("GenericSync")
    lateinit var authWrapper: AuthLayerWrapper

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var licenseService: LicenseService

    @Inject
    lateinit var wdb: WorkDatabase

    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @OptIn(FlowPreview::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // minimum SDK 30 (Android 11)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.prefs_sync_min_sdk_title)
                .setMessage(getString(R.string.prefs_sync_min_sdk_message, Build.VERSION.RELEASE))
                .setPositiveButton(R.string.dialog_ok, null)
                .setOnDismissListener { this.requireActivity().onBackPressedDispatcher.onBackPressed() }
                .setCancelable(false)
                .show()
            return
        }

        setInitialState()

        if (activity?.intent?.extras?.getString("action") == "ResetLicense")
            runBlocking {
                licenseService.resetSavedLicense(requireContext())
            }

        authWrapper.initialize(requireContext())
        updateLicenseStatus()

        lifecycleScope.launch {
            authWrapper.state.collect {
                Log.d("Synchronization", "CurrentState=${it.name}")
                when {
                    it == AuthState.WaitingToStart || it == AuthState.NeedToSignIn -> {
                        hideProgress()
                        findPreference<Preference>("sign_in")?.isEnabled = true
                    }

                    (it > AuthState.WaitingToStart && it < AuthState.NeedToSignIn) || it == AuthState.SigningIn -> {
                        findPreference<Preference>("sign_in")?.isEnabled = false
                        showProgress(getString(R.string.prefs_sync_signing_in))
                    }

                    it == AuthState.SigningOut -> {
                        findPreference<Preference>("sign_out")?.isEnabled = false
                        showProgress(getString(R.string.prefs_sync_signing_out))
                    }

                    it == AuthState.SignedIn -> {
                        signedInState()
                        hideProgress()
                        if (licenseService.currentStatus == LicenseCheckState.NothingToDo) {
                            findPreference<Preference>("purchase_subscription")?.apply {
                                isVisible =
                                    authWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
                                isEnabled = true
                            }
                        }
                        if (licenseService.currentStatus == LicenseCheckState.Done && (!hasLicense || licenseData == null))
                            licenseService.refreshLicenceStatus(requireContext())
                        freeMonthDialog()
                    }

                    it == AuthState.SignedOut -> {
                        signedOutState()
                        updateLicenseStatus()
                        hideProgress()
                    }
                }
            }
        }
        lifecycleScope.launch {
            licenseService.status.collect {
                Log.d("Synchronization", "LicenseCheckState=${it.name}")
                when (it) {
                    in LicenseCheckState.GettingServerLicense..LicenseCheckState.RegettingServerLicense -> {
                        showProgress(getString(R.string.prefs_sync_license_getting_data))
                    }

                    LicenseCheckState.Done -> {
                        hideProgress()
                    }

                    LicenseCheckState.NothingToDo -> {
                        authWrapper.initialize(requireActivity(), false)
                    }

                    else -> {
                        hasLicense = false
                    }
                }
            }
        }
        lifecycleScope.launch {
            licenseService.licenseStatus.collect {
                hasLicense = true
                licenseData = it
                updateLicenseStatus()
                freeMonthDialog()
            }
        }
        lifecycleScope.launch {
            licenseService.licenseDataStatus.filter { !it.succeed }.collect {
                showError(it.error ?: "")
                if (it.statusCode == "401") {
                    authWrapper.initialize(requireActivity(), true)
                }
            }
        }
        lifecycleScope.launch {
            licenseService.savedLicense(requireContext())?.let {
                licenseData = it
                hasLicense = true
                updateLicenseStatus()
            } ?: run {
                licenseService.refreshLicenceStatus(requireContext())
            }
        }
        lifecycleScope.launch {
            progressHideChannel.consumeAsFlow()
                .debounce(300)
                .collect { hideProgress(true) }
        }

        findPreference<Preference>("view_sync_log")?.isVisible =
            preferenceAccessor.extendedPreferences
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    SynchronizationWorker.getWorkInfosFlow(requireContext())
                        .collect(::updateSyncButtonStatus)
                }
                launch {
                    wdb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
                        .filterNotNull()
                        .collect(::refreshSyncStatusWithWork)
                }
            }
        }
    }

    private suspend fun refreshSyncStatusWithWork(work: Work?) {
        if (work == null) {
            updateLastSyncStatus(null, null)
        } else {
            wdb.worklogDao.get(work.id)
                .map { log -> log.firstOrNull { x -> x.name == "SyncResult.finish" } }
                .collect { log ->
                    updateLastSyncStatus(work, log)
                }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) =
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            "sign_in" -> {
                authWrapper.initialize(requireActivity(), true)
                return true
            }

            "sign_out" -> {
                lifecycleScope.launch {
                    licenseService.resetSavedLicense(requireContext())
                }
                authWrapper.signOut()
                hasLicense = false
                licenseData = null
                return true
            }

            "purchase_subscription" -> {
                subscriptionHelper?.close()
                subscriptionHelper = SubscriptionHelper(
                    purchaseService,
                    licenseService,
                    authWrapper,
                    lifecycleScope
                ).apply {
                    setShowProgressHandler { text -> showProgress(text) }
                    setHideProgressHandler { hideProgress() }
                    setErrorHandler {
                        findPreference<Preference>("license_status")?.setSummary(R.string.prefs_sync_license_error)
                    }
                }
                subscriptionHelper?.launchBilling(requireActivity(), requireView())
                return true
            }

            "license_status" -> {
                if ((preference.summary ?: "").contains("401")) {
                    lifecycleScope.launch {
                        authWrapper.signOut().filter { it }
                            .collect { authWrapper.initialize(requireActivity(), true) }
                    }
                } else {
                    lifecycleScope.launch {
                        licenseService.refreshLicenceStatus(requireContext())
                    }
                }
            }

            "support_request" -> {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        String.format(
                            "#MoneyWallet %s sync license support request",
                            BuildConfig.VERSION_NAME
                        )
                    )
                    val detailsBuilder = StringBuilder(700)
                        .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
                        .appendLine("License validity is ${licenseData?.validity} (id is ${licenseData?.id})")
                        .append("UserId=").appendLine(authWrapper.userId)
                        .append("App ").appendLine(BuildConfig.VERSION_NAME)
                        .append("Android ").append(Build.VERSION.RELEASE).append(" SDK")
                        .appendLine(Build.VERSION.SDK_INT)
                        .appendLine("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                        .append("Flavor=").appendLine(BuildConfig.FLAVOR)
                        .appendLine(if (preferenceAccessor.isProVersion) "Pro" else "(NoPro)")
                        .appendLine("DB_VERSION=$DB_VERSION")
//                    database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC").use {cursor ->
//                        if (cursor.moveToNext()) {
//                            detailsBuilder
//                                .append("Last DB update: ")
//                                .append("Date=").append(cursor.getString(0)).append(", ")
//                                .append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                .append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                .append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }
                    detailsBuilder
                        .appendLine()
                        .appendLine("Describe your problem...")

                    putExtra(Intent.EXTRA_TEXT, detailsBuilder.toString())
                }
                startActivity(Intent.createChooser(emailIntent, "Send email..."))
            }

            PreferencesHelper.SYNC_ENABLED -> {
                val checked = (preference as? SwitchPreference)?.isChecked == true
                if (checked && licenseData?.isValid == true) {
                    // Data processing information
                    val prefs =
                        requireContext().getSharedPreferences("sync_data", Context.MODE_PRIVATE)
                    if (prefs.getLong("ever_asked", 0L) == 0L)
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.prefs_sync_data_processing)
                            .setMessage(R.string.prefs_sync_data_processing_message)
                            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                                checkSharedDataConflict()
                            }
                            .setOnDismissListener {
                                prefs.edit().putLong("ever_asked", Date().time).apply()
                            }
                            .show()
                    else
                        checkSharedDataConflict()
                }
                if (!checked) {
                    PreferencesHelper.setAutoSyncEnabled(requireContext(), false)
                    findPreference<SwitchPreference>(PreferencesHelper.AUTO_SYNC)?.isChecked = false
                    if (licenseData?.isValid != true) {
                        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.isEnabled =
                            false
                    }
                    if (licenseData?.isValid != true || authWrapper.currentState != AuthState.SignedIn) {
                        findPreference<Preference>("auto_sync_period")?.isEnabled = true
                        findPreference<Preference>("auto_sync_wifi_only")?.isEnabled = true
                    }
                    if (authWrapper.currentState != AuthState.SignedIn) {
                        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.isVisible =
                            false
                    }
                }
                findPreference<Preference>("auto_sync_section")?.isVisible = checked
                findPreference<Preference>("sync_button")?.isVisible = checked
                findPreference<Preference>("sync_status")?.isVisible = checked
                findPreference<Preference>("sync_notifications")?.isVisible = checked
            }

            PreferencesHelper.AUTO_SYNC -> {
                if (licenseData?.isValid != true || authWrapper.currentState != AuthState.SignedIn) {
                    findPreference<Preference>("auto_sync_period")?.isEnabled = true
                    findPreference<Preference>("auto_sync_wifi_only")?.isEnabled = true
                }

            }

            "sync_button" -> {
                try {
                    val info = SynchronizationWorker.getWorkInfos(requireContext())
                    if (info.any { it.state == WorkInfo.State.RUNNING }) {
                        Snackbar.make(requireView(), "Already running sync", Snackbar.LENGTH_LONG)
                            .show()
                        return true
                    }
                } catch (ignored: ExecutionException) {
                }

                SynchronizationWorker.launchOnce(
                    requireContext(),
                    userId = authWrapper.userId,
                    authHeader = authWrapper.authHeader,
                    wifiOnly = false
                )
            }

            "last_sync_status" -> {
                lifecycleScope.launch {
                    wdb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
                        .filterNotNull()
                        .collect { lastFinishedWork ->
                            val log = wdb.worklogDao.get(lastFinishedWork.id)
                                .map { log -> log.firstOrNull { x -> x.name == "SyncResult.finish" } }
                                .firstOrNull() ?: return@collect

                            val syncResult = if (log.value.isNullOrBlank())
                                "<empty>"
                            else
                                Json.decodeFromString<SyncResult>(log.value ?: return@collect)
                                    .toString()
                            Snackbar.make(
                                requireActivity().findViewById<View>(android.R.id.content).rootView,
                                syncResult,
                                Snackbar.LENGTH_SHORT
                            ).show()

                            return@collect
                        }
                }
                return true
            }

            "view_sync_log" -> {
                requireActivity().supportFragmentManager
                    .beginTransaction()
                    .replace(R.id.fragment_container, SynchronizationLogFragment())
                    .addToBackStack("sync log")
                    .commit()
                return true
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onDestroyView() {
        super.onDestroyView()

        hideProgress(true)
        subscriptionHelper?.close()
        subscriptionHelper = null
    }

    private fun signedInState() {
        findPreference<Preference>("auth_provider")?.apply {
            isEnabled = false
        }
        findPreference<Preference>("support_request")?.isVisible = true
        findPreference<Preference>("sign_in")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("sign_out")?.apply {
            isEnabled = true
            isVisible = true
        }
        findPreference<Preference>("purchase_subscription")?.apply {
            isEnabled = true
            isVisible =
                authWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
        }
        val syncEnabled = PreferencesHelper.getSyncEnabled(requireContext())
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.apply {
            isEnabled = (hasLicense && licenseData?.isValid == true) || syncEnabled
            isVisible = true
        }
        findPreference<Preference>("sync_manually")?.isVisible = true
        findPreference<Preference>("auto_sync")?.isEnabled = true
        findPreference<Preference>("auto_sync_section")?.isVisible = syncEnabled
        findPreference<Preference>("auto_sync_period")?.isEnabled = true
        findPreference<Preference>("auto_sync_wifi_only")?.isEnabled = true
        findPreference<Preference>("sync_button")?.isVisible = syncEnabled
        findPreference<Preference>("sync_status")?.isVisible = syncEnabled
        findPreference<Preference>("sync_notifications")?.isVisible = syncEnabled
    }

    private fun signedOutState() {
        findPreference<Preference>("auth_provider")?.apply {
            isEnabled = true
        }
        findPreference<Preference>("support_request")?.isVisible = false
        findPreference<Preference>("sign_in")?.apply {
            isEnabled = true
            isVisible = true
        }
        findPreference<Preference>("sign_out")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("purchase_subscription")?.apply {
            isVisible = false
        }
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.apply {
            isEnabled = false
            isVisible = false
        }
        findPreference<Preference>("sync_manually")?.isVisible = false
        findPreference<Preference>("auto_sync")?.isEnabled = false
        findPreference<Preference>("auto_sync_section")?.isVisible = false
        findPreference<Preference>("sync_button")?.isVisible = false
        findPreference<Preference>("sync_status")?.isVisible = false
        findPreference<Preference>("sync_notifications")?.isVisible = false
    }

    private var progress: Snackbar? = null
    private val progressHideChannel = Channel<Int>()

    private fun showProgress(message: String) {
        if (view == null) {
            hideProgress()
            return
        }

        if (progress == null) {
            progress = Snackbar.make(requireView(), message, Snackbar.LENGTH_INDEFINITE)
            val item = ProgressBar(context)
            (progress?.view?.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)?.addView(
                item,
                0
            )
            //(progress?.view as? Snackbar.SnackbarLayout)?.addView(ProgressBar(context), 0)
        } else
            progress?.setText(message)
        progress?.show()
    }

    private fun hideProgress(immediate: Boolean = false) {
        if (immediate) {
            doHideProgress()
        } else {
            lifecycleScope.launch {
                progressHideChannel.send(1)
            }
        }
    }

    private fun doHideProgress() {
        progress?.dismiss()
        progress = null
    }

    private fun updateLicenseStatus() {
        val syncEnabled = PreferencesHelper.getSyncEnabled(requireContext())
        val preference = findPreference<Preference>("license_status")
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.isEnabled =
            (hasLicense && licenseData?.isValid == true) || syncEnabled
        if (!hasLicense) {
            preference?.setTitle(R.string.prefs_sync_license_no_data)
            preference?.summary = null
            findPreference<Preference>("purchase_subscription")?.isVisible =
                authWrapper.currentState == AuthState.SignedIn
        } else if (licenseData != null) {
            preference?.summary =
                getString(R.string.prefs_sync_license_purchased_from, licenseData!!.purchaseStore)
            findPreference<Preference>("purchase_subscription")?.apply {
                isEnabled = true
                isVisible = authWrapper.currentState == AuthState.SignedIn && !licenseData!!.isValid
            }
            if (licenseData!!.isValid) {
                preference?.title = getString(
                    if (licenseData!!.isFree)
                        R.string.prefs_sync_license_free_license
                    else
                        R.string.prefs_sync_license_purchased_license,
                    DateFormat.getDateInstance(DateFormat.LONG).format(licenseData!!.expiresOn)
                )
            } else {
                preference?.title = getString(
                    when {
                        licenseData!!.validity == Validity.NotChecked ->
                            R.string.prefs_sync_license_not_approved

                        Calendar.getInstance(Locale.getDefault()).timeInMillis > licenseData!!.expiresOn.time ->
                            R.string.prefs_sync_license_expired

                        !licenseData!!.isActive ->
                            R.string.prefs_sync_license_not_active

                        else ->
                            R.string.prefs_sync_license_invalid
                    }
                )
            }
        } else if (authWrapper.currentState == AuthState.SignedIn) {
            preference?.setTitle(R.string.prefs_sync_license_no_data)
            findPreference<Preference>("purchase_subscription")?.apply {
                isVisible =
                    authWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
                isEnabled = true
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        subscriptionHelper?.onActivityResult(requestCode, resultCode, data)
    }

    private fun showError(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }

    private var showedFreeMonthDialog = false
    private fun freeMonthDialog() {
        if (preferenceAccessor.proVersionStatus != PurchaseStatus.Purchased
            || !hasLicense
            || licenseData?.isValid == true
            || licenseData?.hadFree == true
            || authWrapper.currentState != AuthState.SignedIn
            || showedFreeMonthDialog
        )
            return

        showedFreeMonthDialog = true
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.prefs_sync_free_title)
            .setMessage(R.string.prefs_sync_free_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.prefs_sync_free_agree) { _, _ ->
                lifecycleScope.launch {
                    purchaseProVersion(
                        requireContext(),
                        licenseService,
                        purchaseService,
                        authWrapper
                    )
                    // Update license
                    licenseService.refreshLicenceStatus(requireContext())
                }
            }
            .setCancelable(false)
            .show()
    }

    private fun updateSyncButtonStatus(infoList: List<WorkInfo>) {
        val hasRunning = infoList.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }

        val info = infoList.maxByOrNull { workInfo ->
            max(
                workInfo.progress.getLong(
                    "LAST_EXECUTED_TIME",
                    0
                ),
                workInfo.outputData.getLong(
                    "LAST_EXECUTED_TIME",
                    0
                )
            )
        } ?: return

        val progress = info.progress.getInt(SynchronizationWorker.PROGRESS_VALUE, -1)
        val progressMessage =
            info.progress.getString(SynchronizationWorker.PROGRESS_MESSAGE)
        val preference = findPreference<Preference>("sync_button")
        preference?.summary = when {
            info.state.isFinished || !hasRunning -> getString(R.string.prefs_sync_button_description)
            !progressMessage.isNullOrEmpty() && progress >= 0 -> "$progressMessage…$progress%"
            progress >= 0 -> "${getString(R.string.prefs_sync_button_progress)}$progress%"
            !progressMessage.isNullOrEmpty() -> progressMessage
            else -> getString(R.string.prefs_sync_button_progress)
        }

        (preference?.icon as? AnimatedVectorDrawable)?.let { iconDrawable ->
            if (hasRunning && !iconDrawable.isRunning)
                iconDrawable.start()
            else if (!hasRunning && iconDrawable.isRunning)
                iconDrawable.stop()
        }
        preference?.isEnabled = !hasRunning

        lifecycleScope.launch {
            wdb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
                .filterNotNull()
                .collect(::refreshSyncStatusWithWork)
        }
    }

    private fun updateLastSyncStatus(work: Work?, worklog: Worklog?) {
        findPreference<Preference>("last_sync_status")?.isVisible = work != null
        if (work == null)
            return

        val syncResultString = worklog?.value
        val totalChanges = if (!syncResultString.isNullOrBlank()) {
            val syncResult = Json.decodeFromString<SyncResult>(syncResultString)
            (syncResult.changesAppliedOnClient?.totalAppliedChanges ?: 0) +
                    (syncResult.changesAppliedOnServer?.totalAppliedChanges ?: 0)
        } else {
            0
        }

        findPreference<Preference>("last_sync_status")?.let { preference ->
            val summaryBuilder = StringBuilder(500)
                .appendLine(
                    DateUtils.getRelativeTimeSpanString(
                        work.startDate.time,
                        Calendar.getInstance(Locale.getDefault()).time.time,
                        DateUtils.MINUTE_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_ALL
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

    private fun setInitialState() {
        if (!PreferencesHelper.getSyncEnabled(requireContext()))
            return

        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.isVisible = true

        if (!PreferencesHelper.getAutoSyncEnabled(requireContext()))
            return

        findPreference<PreferenceCategory>("auto_sync_section")?.isVisible = true
        findPreference<Preference>(PreferencesHelper.AUTO_SYNC)?.isEnabled = true
        findPreference<Preference>("auto_sync_period")?.isEnabled = false
        findPreference<Preference>("auto_sync_wifi_only")?.isEnabled = false
    }

    private fun checkSharedDataConflict() {
        // Checking conflict with SharedData
        if (PreferencesHelper.getSharedDataEnabled(requireContext())) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.prefs_sync_shared_data_warning_title)
                .setMessage(R.string.prefs_sync_shared_data_warning_message)
                .setPositiveButton(R.string.prefs_sync_shared_data_warning_disable) { _, _ ->
                    PreferencesHelper.setSharedDataEnabled(
                        requireContext(),
                        false
                    )
                }
                .setNegativeButton(R.string.prefs_sync_shared_data_warning_leave, null)
                .setNeutralButton(R.string.prefs_sync_shared_data_warning_reconfigure) { _, _ ->
                    requireActivity().intent.apply {
                        putExtra("navigateTo", "shared_data_preferences")
                        // Additional flag to disable "sync enabled check" dialog
                        putExtra("fromSync", true)
                    }
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
                .setCancelable(false)
                .show()
        }
    }
}
