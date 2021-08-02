package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreference
import androidx.work.*
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Encryption.decrypt
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.cloud.OneDriveAuthenticator
import ru.alexeystarchikov.moneywallet.cloud.OneDriveService
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.checkDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import java.io.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import kotlin.math.max

class DatabasePreferenceFragment : PreferenceFragmentCompat() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var authenticator: OneDriveAuthenticator

    @Inject
    lateinit var mWrapper: OneDriveService

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    private var contentObserver: ActivityResultLauncher<String> =
        registerForActivityResult(GetContent()) { uri: Uri? -> restoreDatabaseFromUri(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        if (!mDatabase.accountDao.hasItems()) {
            disableAccountSensitive("database_export_excel")
            disableAccountSensitive("database_export_csv")
            disableAccountSensitive("run_database_check")
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        BackupWorker.getWorkInfosLiveData()
    }

    private val sharedPreferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == PreferencesHelper.DATABASE_AUTO_BACKUP) {
                findPreference<SwitchPreference>(PreferencesHelper.DATABASE_AUTO_BACKUP)?.isChecked =
                    sharedPreferences?.getBoolean(key, false)
                        ?: false
            }
        }

    override fun onStart() {
        super.onStart()
        PreferenceManager.getDefaultSharedPreferences(requireActivity())
            .registerOnSharedPreferenceChangeListener(sharedPreferenceChangeListener)
    }

    override fun onStop() {
        super.onStop()
        PreferenceManager.getDefaultSharedPreferences(requireActivity())
            .unregisterOnSharedPreferenceChangeListener(sharedPreferenceChangeListener)
    }

    override fun onDestroy() {
        contentObserver.unregister()
        super.onDestroy()
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_database, rootKey)
    }

    override fun onDisplayPreferenceDialog(preference: Preference) {
        var dialogFragment: DialogFragment? = null
        if (preference is DatabaseResetPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment =
                DatabaseResetPreferenceDialogFragmentCompat.newInstance(preference.getKey())
        } else if (preference is DatabaseExcelExportPreference && context != null) {
            dialogFragment =
                if (PreferencesHelper.isProVersion(requireContext())) DatabaseExcelExportPreferenceDialogFragmentCompat.newInstance(
                    preference.getKey()
                ) else return
        } else if (preference is DatabaseCsvExportPreference && context != null) {
            dialogFragment =
                if (PreferencesHelper.isProVersion(requireContext())) DatabaseCsvExportPreferenceDialogFragmentCompat.newInstance(
                    preference.getKey()
                ) else return
        }
        if (dialogFragment != null) {
            // The dialog was created (it was one of our custom Preferences), show the dialog for it
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(
                parentFragmentManager, "android.support.v7.preference" +
                        ".PreferenceFragment.DIALOG"
            )
        } else {
            // Dialog creation could not be handled here. Try with the super method.
            super.onDisplayPreferenceDialog(preference)
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        val activity: Activity? = activity
        if (activity == null || preference.key == null) return super.onPreferenceTreeClick(
            preference
        )
        when (preference.key) {
            "button_database_backup" -> {
                AlertDialog.Builder(activity)
                    .setTitle(R.string.prefs_database_backup_select_target_title)
                    .setSingleChoiceItems(
                        R.array.prefs_database_backup_target,
                        -1
                    ) { dialogInterface: DialogInterface, what: Int ->
                        if (what == 0) {
                            backupToOneDrive()
                        } else {
                            backupToOtherApp()
                        }
                        dialogInterface.dismiss()
                    }
                    .create()
                    .show()
                return true
            }
            "button_database_restore" -> {
                contentObserver.launch("*/*")
                return true
            }
            "button_database_shrink" -> {
                val oldLength = activity.getDatabasePath("moneywallet.sqlite").length()
                mDatabase.openHelper.writableDatabase.execSQL("VACUUM;")
                val newLength = activity.getDatabasePath("moneywallet.sqlite").length()
                refreshShrink()
                Toast
                    .makeText(
                        activity,
                        activity.getString(
                            R.string.prefs_database_shrink_complete,
                            (oldLength - newLength) / 1024.0
                        ),
                        Toast.LENGTH_LONG
                    )
                    .show()
                return true
            }
            "database_export_excel", "database_export_csv" -> {
                if (!PreferencesHelper.isProVersion(activity)) {
                    AlertDialog.Builder(activity)
                        .setTitle(if (preference.key == "database_export_csv") R.string.prefs_database_export_csv_title else R.string.prefs_database_export_excel_title)
                        .setMessage(if (preference.key == "database_export_csv") R.string.prefs_database_export_csv_not_available else R.string.prefs_database_export_excel_not_available)
                        .setPositiveButton(R.string.prefs_purchase) { _: DialogInterface?, _: Int ->
                            BillingHelper(activity, selectMobileServiceType)
                                .setOnPurchaseListener { x: Boolean ->
                                    if (x) preference.performClick()
                                }
                                .purchaseProVersion()
                        }
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show()
                }
                return true
            }
            "run_database_check" -> {
                DatabaseMaintenanceWorker.runManually(activity)
                return true
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launchWhenCreated {
            refreshLastAutoBackup()
        }
        refreshShrink()
    }

    private fun prepareDatabaseBackup(): ByteArray? {
        PreferencesHelper.backupValues(requireContext(), mDatabase.optionDao)
        mDatabase.openHelper.writableDatabase.execSQL("VACUUM;")
        val `is`: InputStream
        var data: ByteArray? = null
        try {
            `is` = FileInputStream(requireActivity().getDatabasePath("moneywallet.sqlite"))
            data = encrypt(`is`)
            `is`.close()
        } catch (e: Exception) {
            logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup")
        }
        return data
    }

    private fun backupToOneDrive() {
        BackupWorker.launchOnce(requireContext())

        val data = prepareDatabaseBackup()
        if (data == null || data.isEmpty()) {
            Toast.makeText(
                activity,
                "Error while preparing database backup for OneDrive",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val snackbar = Snackbar.make(
            requireView(),
            "Upload progress: 0%%",
            Snackbar.LENGTH_INDEFINITE
        ).apply {
            val item = ProgressBar(context)
            (this.view.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)?.addView(
                item,
                0
            )
            show()
        }
        lifecycleScope.launch(Dispatchers.IO) {
            authenticator.initialize(requireActivity(), true)
            mWrapper.init()
            mWrapper.sendBackup(
                data,
                SimpleDateFormat(
                    "yyyy-MM-dd-HH-mm-ss",
                    Locale.getDefault()
                ).format(Calendar.getInstance(Locale.getDefault()).time) + ".sqlite"
            )
                .catch { error ->
                    withContext(Dispatchers.Main) {
                    }
                }
                .onCompletion { error ->
                    withContext(Dispatchers.Main) {
                        (snackbar.view.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)
                            ?.removeViewAt(0)
                        if (error != null)
                            snackbar.setText(
                                """
                Upload error
                ${error.message}
                """.trimIndent()
                            ).setAction(R.string.dialog_ok, null).show()
                        else
                            snackbar.setText(R.string.prefs_backup_backup_success)
                                .setDuration(Snackbar.LENGTH_SHORT).show()
                    }
                }
                .distinctUntilChanged()
                .collect { progress ->
                    Log.d("PROGRESS", progress.toString())
                    withContext(Dispatchers.Main) {
                        snackbar.setText("Upload progress: $progress%").show()
                    }
                }
        }
    }

    private fun backupToOtherApp() {
        val shareIntent = Intent()
        shareIntent.action = Intent.ACTION_SEND
        val filename = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss",
            Locale.getDefault()
        ).format(Calendar.getInstance(Locale.getDefault()).time) + ".sqlite"
        shareIntent.type = "application/octet-stream"
        if (activity == null) return
        val backupFolder = File(requireActivity().filesDir.path + "/backups")
        if (!backupFolder.exists()) {
            if (!backupFolder.mkdir()) {
                return
            }
        } else {
            val files = backupFolder.listFiles()
            if (files != null) {
                for (file in files) {
                    if (!file.delete()) {
                        Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                    }
                }
            }
        }
        try {
            val data = prepareDatabaseBackup()
            if (data == null || data.isEmpty()) {
                Toast.makeText(
                    activity,
                    "Error while preparing database backup for other app",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            val os = FileOutputStream(backupFolder.path + "/" + filename)
            os.write(data, 0, data.size)
            os.close()
        } catch (e: Exception) {
            logError(e, "DatabasePreferenceFragment.backupToOtherApp")
            return
        }
        val file = File(backupFolder, filename)
        shareIntent.putExtra(
            Intent.EXTRA_STREAM,
            FileProvider.getUriForFile(requireActivity(), BuildConfig.APPLICATION_ID, file)
        )
        startActivity(
            Intent.createChooser(
                shareIntent,
                resources.getText(R.string.prefs_database_backup_select_target_title)
            )
        )
    }

    private fun restoreDatabaseFromUri(uri: Uri?) {
        // Get the Uri of the selected file
        if (uri == null || activity == null)
            return

        var `is`: InputStream? = null
        var os: OutputStream? = null
        var restored = false
        try {
            mDatabase.close()
            `is` = requireActivity().contentResolver.openInputStream(uri)
            if (`is` != null) {
                os = FileOutputStream(requireActivity().getDatabasePath("temp.sqlite"))
                val header = ByteArray(15)
                var read = `is`.read(header, 0, header.size)
                if (`is`.markSupported()) {
                    `is`.reset()
                } else {
                    `is`.close()
                    `is` = requireActivity().contentResolver.openInputStream(uri)
                }
                if (`is` != null && read > 0) {
                    if (String(header) != "SQLite format 3") {
                        //No SQLite header - decrypting
                        decrypt(`is`, os)
                    } else {
                        //SQLite header - coping file "as is"
                        os.write(header, 0, header.size)
                        val buffer = ByteArray(4 * 1024) // or other buffer size
                        while (`is`.read(buffer).also { read = it } != -1) {
                            os.write(buffer, 0, read)
                        }
                        os.flush()
                    }
                }
            }
        } catch (e: Exception) {
            if (e is FileNotFoundException)
                Toast.makeText(
                    requireContext(),
                    "Cannot file file from uri: $uri",
                    Toast.LENGTH_LONG
                ).show()
            else
                logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent")
        } finally {
            try {
                `is`?.close()
            } catch (e: IOException) {
                logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent.is-close")
            }
            try {
                os?.close()
                restored = true
            } catch (e: IOException) {
                logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent.os-close")
            }
        }
        if (restored) {
            when (val error = checkDatabase(requireActivity(), "temp.sqlite")) {
                DatabaseHelper.Error.NoError ->
                    doDatabaseRestore()
                DatabaseHelper.Error.IncompatibleVersion ->
                    AlertDialog.Builder(requireActivity())
                        .setTitle(R.string.prefs_database_section_restoring)
                        .setMessage(R.string.prefs_restore_restore_error_incompatible)
                        .setPositiveButton(R.string.prefs_restore_incompatible) { _, _ -> doDatabaseRestore() }
                        .setNegativeButton(R.string.dialog_cancel) { _, _ ->
                            SQLiteDatabase.deleteDatabase(
                                requireActivity().getDatabasePath("temp.sqlite")
                            )
                        }
                        .create()
                        .show()
                else -> {
                    val errorDetails = when (error) {
                        DatabaseHelper.Error.RunMigration -> getString(R.string.prefs_restore_restore_error_run_migration)
                        DatabaseHelper.Error.DatabaseCreate -> getString(R.string.prefs_restore_restore_error_database_create)
                        DatabaseHelper.Error.DatabaseHelper -> getString(R.string.prefs_restore_restore_error_database_helper)
                        DatabaseHelper.Error.DatabaseQuery -> getString(R.string.prefs_restore_restore_error_database_query)
                        else -> "<Unknown> ($error)"
                    }
                    AlertDialog.Builder(requireActivity())
                        .setTitle(R.string.prefs_database_section_restoring)
                        .setMessage(
                            getString(
                                R.string.prefs_restore_restore_error,
                                errorDetails
                            )
                        )
                        .setPositiveButton(R.string.dialog_ok, null)
                        .setOnDismissListener {
                            SQLiteDatabase.deleteDatabase(
                                requireActivity().getDatabasePath(
                                    "temp.sqlite"
                                )
                            )
                        }
                        .create()
                        .show()
                }
            }
        }
    }

    private fun doDatabaseRestore() {
        //Stopping scheduled worker
        try {
            WorkManager.getInstance(requireContext())
                .cancelUniqueWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME).result
        } catch (ignored: Exception) {
        }
        mDatabase.close()
        SQLiteDatabase.deleteDatabase(requireActivity().getDatabasePath("moneywallet.sqlite"))
        requireActivity().getDatabasePath("temp.sqlite")
            .renameTo(requireActivity().getDatabasePath("moneywallet.sqlite"))
        PreferencesHelper.readyToRestore(activity)
        Toast.makeText(
            activity,
            R.string.prefs_restore_restore_success,
            Toast.LENGTH_LONG
        ).show()
        triggerRebirth(requireActivity(), MainActivity::class.java)
        SQLiteDatabase.deleteDatabase(requireActivity().getDatabasePath("temp.sqlite"))
    }

    private fun refreshShrink() {
        val preference = findPreference<Preference>("button_database_shrink")
        if (preference != null && activity != null) preference.summary = getString(
            R.string.prefs_database_shrink_description,
            requireActivity().getDatabasePath("moneywallet.sqlite").length() / 1024.0
        )
    }

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = BackupWorker::class.java.simpleName
    )

    private suspend fun refreshLastAutoBackup() {
        if (context == null) return
        val preference =
            findPreference<SwitchPreference>(PreferencesHelper.DATABASE_AUTO_BACKUP)
                ?: return
        if (!preference.isChecked) {
            preference.summary = null
            return
        }
        try {
            val info = BackupWorker.getPeriodicWorkInfos(requireContext())
                .maxByOrNull { workInfo ->
                    max(
                        workInfo.progress.getLong(
                            BasicCoroutineWorker.LAST_EXECUTED_TIME,
                            0
                        ),
                        workInfo.outputData.getLong(
                            BasicCoroutineWorker.LAST_EXECUTED_TIME,
                            0
                        )
                    )
                }

            if (info != null) {
                var timeStamp =
                    info.outputData.getLong(BasicCoroutineWorker.LAST_EXECUTED_TIME, -1)
                if (timeStamp <= 0) {
                    val workerResults =
                        BasicCoroutineWorker.getResults(requireContext().dataStore)
                    if (!workerResults.second && workerResults.third) {
                        timeStamp = workerResults.first
                    }
                }
                if (timeStamp <= 0) {
                    preference.summary = null
                } else {
                    val calendar = Calendar.getInstance(Locale.getDefault())
                    calendar.timeInMillis = timeStamp
                    preference.summary =
                        SimpleDateFormat.getDateTimeInstance().format(calendar.time)
                }
            } else {
                preference.summary = null
            }
        } catch (ignored: ExecutionException) {
            preference.summary = null
        } catch (ignored: InterruptedException) {
            preference.summary = null
        }
    }

    private fun disableAccountSensitive(preferenceKey: String) {
        findPreference<Preference>(preferenceKey)?.apply {
            isEnabled = false
            setSummary(R.string.prefs_database_export_not_available_without_accounts)
        }
    }
}
