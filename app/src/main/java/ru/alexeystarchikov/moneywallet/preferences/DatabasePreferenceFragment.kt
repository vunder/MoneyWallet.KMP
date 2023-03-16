package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreference
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.checkDatabase
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.io.*
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Named
import kotlin.time.ExperimentalTime
import kotlin.time.measureTime

@AndroidEntryPoint
class DatabasePreferenceFragment : PreferenceFragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    @Named("OneDrive")
    lateinit var authenticator: MSALWrapper

    @Inject
    lateinit var wdb: WorkDatabase

    private var backupContentObserver: ActivityResultLauncher<String> =
        registerForActivityResult(GetContent()) { uri: Uri? -> restoreDatabaseFromUri(uri) }
    /// TODO: Remove import from here
    private var importContentObserver: ActivityResultLauncher<String> =
        registerForActivityResult(GetContent()) { uri: Uri? -> importCsvDataFromUri(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!mDatabase.accountDao.hasItems()) {
            disableAccountSensitive("database_import_csv")
            disableAccountSensitive("database_export_excel")
            disableAccountSensitive("database_export_csv")
            disableAccountSensitive("run_database_check")
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                refreshLastAutoBackup()
            }
        }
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
        backupContentObserver.unregister()
        importContentObserver.unregister()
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
        if (preference.key == null)
            return super.onPreferenceTreeClick(preference)

        when (preference.key) {
            "button_database_backup" -> {
                AlertDialog.Builder(requireContext())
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
                backupContentObserver.launch("*/*")
                return true
            }
            "button_database_shrink" -> {
                val oldLength = requireContext().getDatabasePath("moneywallet.sqlite").length()
                mDatabase.openHelper.writableDatabase.execSQL("VACUUM;")
                val newLength = requireContext().getDatabasePath("moneywallet.sqlite").length()
                refreshShrink()
                Toast
                    .makeText(
                        requireContext(),
                        requireContext().getString(
                            R.string.prefs_database_shrink_complete,
                            (oldLength - newLength) / 1024.0
                        ),
                        Toast.LENGTH_LONG
                    )
                    .show()
                return true
            }
            /*"database_import_csv",*/ "database_export_excel", "database_export_csv" -> {
                if (!PreferencesHelper.isProVersion(requireContext())) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(if (preference.key == "database_export_csv") R.string.prefs_database_export_csv_title else R.string.prefs_database_export_excel_title)
                        .setMessage(if (preference.key == "database_export_csv") R.string.prefs_database_export_csv_not_available else R.string.prefs_database_export_excel_not_available)
                        .setPositiveButton(R.string.prefs_purchase) { _: DialogInterface?, _: Int ->
                            BillingHelper(requireActivity())
                                .setOnPurchaseListener {
                                    PreferencesHelper.fulfillProVersion(requireContext(), it)
                                    if (it) preference.performClick()
                                }
                                .purchaseProVersion()
                        }
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show()
                    return false
                } else if (preference.key == "database_import_csv") {
                    importContentObserver.launch("text/*")//*/*
                }
                return true
            }
            "run_database_check" -> {
                DatabaseMaintenanceWorker.runManually(requireContext())
                return true
            }
            else -> {
                if (preference.key.startsWith("saved_backup_")) {
                    val filename = preference.key.removePrefix("saved_backup_")
                    this.requireActivity().supportFragmentManager.let {
                        SavedBackupBottomSheetFragment.newInstance(filename).apply {
                            setFilesUpdatedHandler { refreshSavedBackups() }
                            show(it, tag)
                        }
                    }
                }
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
        refreshSavedBackups()
    }

    private fun prepareDatabaseBackup(path: String): Boolean {
        // Preparing database file
        PreferencesHelper.check(requireContext(), mDatabase)
        PreferencesHelper.backupValues(requireContext(), mDatabase.optionDao)
        mDatabase.openHelper.writableDatabase.execSQL("VACUUM;")

        val outfile = File.createTempFile("dbBackup", ".sqlite", requireContext().cacheDir)
        requireContext().getDatabasePath("moneywallet.sqlite").copyTo(outfile, overwrite = true)

        try {
            DatabaseHelper.DbHelper(requireContext(), outfile.path, null, DB_VERSION)
                .use { it.disableSync() }
        } catch (e: Exception) {
            CrashesHelper.logError(
                e,
                "DatabasePreferenceFragment.prepareDatabaseBackup.deprovision"
            )
            outfile.delete()
            File(outfile.path + "-journal").delete()
            return false
        }

        // Encrypting data
        val inputStream: InputStream
        val outputStream: OutputStream
        return try {
            inputStream =
                FileInputStream(outfile)//requireActivity().getDatabasePath("moneywallet.sqlite"))
            outputStream = FileOutputStream(path)
            val res = Encryption.encrypt(inputStream, outputStream)
            inputStream.close()
            outputStream.close()
            res
        } catch (e: Exception) {
            File(path).delete()
            CrashesHelper.logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup")
            false
        }
    }

    private fun backupToOneDrive() {
        lifecycleScope.launch {
            if (initOneDrive()) {
                BackupWorker.cancelAllSingle(requireContext())
                BackupWorker.launchOnce(requireContext(), authenticator.authHeader)
            }
        }
    }

    private suspend fun initOneDrive(): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(requireActivity(), true)
        CoroutineScope(Dispatchers.IO + Job()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch { channel.send(false) }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    private fun backupToOtherApp() {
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
        val filename = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss",
            Locale.getDefault()
        ).format(Calendar.getInstance(Locale.getDefault()).time) + ".sqlite"
        try {
            val prepared = prepareDatabaseBackup(backupFolder.path + "/" + filename)
            if (!prepared) {
                Toast.makeText(
                    activity,
                    "Error while preparing database backup for other app",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        } catch (e: Exception) {
            CrashesHelper.logError(e, "DatabasePreferenceFragment.backupToOtherApp")
            return
        }
        val file = File(backupFolder, filename)
        val uri = FileProvider.getUriForFile(
            requireActivity(),
            "${BuildConfig.APPLICATION_ID}.provider",
            file
        )
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "application/octet-stream"
            putExtra(
                Intent.EXTRA_STREAM,
                uri
            )
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        val chooser = Intent.createChooser(
            shareIntent,
            resources.getText(R.string.prefs_database_backup_select_target_title)
        )
        val resInfoList = requireActivity().packageManager
            .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            requireActivity().grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        startActivity(chooser)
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
                        Encryption.decrypt(`is`, os)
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
                    "Cannot open file from uri: $uri",
                    Toast.LENGTH_LONG
                ).show()
            else
                CrashesHelper.logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent")
        } finally {
            try {
                `is`?.close()
            } catch (e: IOException) {
                CrashesHelper.logError(
                    e,
                    "DatabasePreferenceFragment.restoreDatabaseFromIntent.is-close"
                )
            }
            try {
                os?.close()
                restored = true
            } catch (e: IOException) {
                CrashesHelper.logError(
                    e,
                    "DatabasePreferenceFragment.restoreDatabaseFromIntent.os-close"
                )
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

    @OptIn(ExperimentalTime::class)
    private fun importCsvDataFromUri(uri: Uri?) {
        if (uri == null)
            return

        try {
            requireActivity().contentResolver.openInputStream(uri).use { inputStream ->
                val importJob = Job()
                val importSnackbar = Snackbar.make(
                    requireActivity().findViewById<View>(android.R.id.content).rootView,
                    getString(R.string.prefs_database_import_from_csv_progress),
                    Snackbar.LENGTH_INDEFINITE
                )
                    .setAction(R.string.dialog_cancel) { importJob.cancel() }
                (importSnackbar.view.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)
                    ?.apply {
                        addView(
                            ProgressBar(context).also {
                                it.layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                it.foregroundGravity = Gravity.CENTER_VERTICAL
                            },
                            0
                        )
                    }
                importSnackbar.show()

//                val handler = CoroutineExceptionHandler { _, throwable ->
//                    importSnackbar.dismiss()
//                    CrashesHelper.logError(throwable, "CSV import")
//
//                    AlertDialog.Builder(requireContext())
//                        .setTitle(R.string.prefs_database_import_from_csv_title)
//                        .setMessage(
//                            getString(
//                                R.string.prefs_database_export_excel_error,
//                                throwable.message ?: throwable.toString()
//                            )
//                        )
//                        .setPositiveButton(R.string.dialog_contact_support) { _: DialogInterface?, _: Int ->
//                            val emailIntent = Intent(Intent.ACTION_SENDTO)
//                            emailIntent.type = "plain/text"
//                            emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("your@email.com"))
//                            emailIntent.putExtra(
//                                Intent.EXTRA_SUBJECT,
//                                String.format(
//                                    "#MoneyWallet %s support request",
//                                    BuildConfig.VERSION_NAME
//                                )
//                            )
//                            emailIntent.putExtra(
//                                Intent.EXTRA_TEXT,
//                                String.format(
//                                    Locale.getDefault(),
//                                    "App %s\nAndroid %s SDK%d Platform %s\n%s, %s\nError while Excel export (%s)",
//                                    BuildConfig.VERSION_NAME,
//                                    Build.VERSION.RELEASE,
//                                    Build.VERSION.SDK_INT,
//                                    BuildConfig.FLAVOR,
//                                    Build.MANUFACTURER,
//                                    Build.MODEL,
//                                    throwable.message ?: throwable.toString()
//                                )
//                            )
//                            startActivity(Intent.createChooser(emailIntent, "Send email..."))
//                        }
//                        .setNegativeButton(R.string.dialog_ignore, null)
//                        .create()
//                        .show()
//                    importJob.cancel()
//                }
                try {
                    val importDuration = measureTime {
                        CsvDataImporter().importData(mDatabase, inputStream!!, importJob)
                        GlobalBus.post(DataChangeNotification("Transaction", null))
                        PreferencesHelper.resetDashboard(requireContext())
                    }
                    importSnackbar.dismiss()
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.prefs_database_import_from_csv_title)
                        .setMessage(
                            getString(R.string.prefs_database_import_from_csv_done, importDuration.toString())
                        )
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show()
                } catch (e: Throwable) {
                    importSnackbar.dismiss()
                    CrashesHelper.logError(e, "CSV import")

                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.prefs_database_import_from_csv_title)
                        .setMessage(
                            getString(
                                R.string.prefs_database_import_from_csv_error,
                                e.message ?: e.toString()
                            )
                        )
                        .setPositiveButton(R.string.dialog_contact_support) { _: DialogInterface?, _: Int ->
                            val emailIntent = Intent(Intent.ACTION_SENDTO)
                            emailIntent.type = "plain/text"
                            emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("your@email.com"))
                            emailIntent.putExtra(
                                Intent.EXTRA_SUBJECT,
                                String.format(
                                    "#MoneyWallet %s support request",
                                    BuildConfig.VERSION_NAME
                                )
                            )
                            emailIntent.putExtra(
                                Intent.EXTRA_TEXT,
                                String.format(
                                    Locale.getDefault(),
                                    "App %s\nAndroid %s SDK%d Platform %s\n%s, %s\nError while Excel export (%s)",
                                    BuildConfig.VERSION_NAME,
                                    Build.VERSION.RELEASE,
                                    Build.VERSION.SDK_INT,
                                    BuildConfig.FLAVOR,
                                    Build.MANUFACTURER,
                                    Build.MODEL,
                                    e.message ?: e.toString()
                                )
                            )
                            startActivity(Intent.createChooser(emailIntent, "Send email..."))
                        }
                        .setNegativeButton(R.string.dialog_ignore, null)
                        .create()
                        .show()
                    importJob.cancel()
                }
//                CoroutineScope(Dispatchers.IO + importJob).launch(handler) {
//                    CsvDataImporter().importData(mDatabase, inputStream!!, importJob)
//                }
            }
        } catch (e: Throwable) {
            if (e is FileNotFoundException)
                Toast.makeText(
                    requireContext(),
                    "Cannot open file from uri: $uri",
                    Toast.LENGTH_LONG
                ).show()
            else
                CrashesHelper.logError(e, "DatabasePreferenceFragment.importCsvDataFromUri")
        }
    }

    private fun doDatabaseRestore() {
        PreferencesHelper.setAutoSyncEnabled(requireContext(), false)
        PreferencesHelper.setSyncEnabled(requireContext(), false)
        mDatabase.close()
        SQLiteDatabase.deleteDatabase(requireActivity().getDatabasePath("moneywallet.sqlite"))
        requireActivity().getDatabasePath("temp.sqlite")
            .renameTo(requireActivity().getDatabasePath("moneywallet.sqlite"))
        PreferencesHelper.readyToRestore(requireContext())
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

    private fun refreshSavedBackups() {
        findPreference<PreferenceCategory>("saved_backups")?.apply {
            removeAll()
            val savedFilesDir = File(context.filesDir.path + "/Copies")
            if (!savedFilesDir.exists() || savedFilesDir.list()?.isNotEmpty() != true) {
                isVisible = false
            } else {
                isVisible = true
                summary = getString(
                    R.string.prefs_database_saved_backups_description,
                    savedFilesDir.list()?.size
                )
                savedFilesDir.list()?.forEach {
                    val preference = Preference(requireContext()).apply {
                        key = "saved_backup_$it"
                        title = it
                        isSingleLineTitle = true
                        summary = getString(
                            R.string.prefs_database_saved_backups_file,
                            File("${savedFilesDir.path}/$it").length() / 1024f
                        )
                        isIconSpaceReserved = false
                    }
                    addPreference(preference)
                }
            }
        }
    }

    private suspend fun refreshLastAutoBackup() {
        val preference =
            findPreference<SwitchPreference>(PreferencesHelper.DATABASE_AUTO_BACKUP)
                ?: return
        if (!preference.isChecked) {
            preference.summary = null
            return
        }

        wdb.workDao.lastTaskWork(BackupWorker::class.java.name).collect { lastFinishedWork ->
            if (lastFinishedWork != null) {
                preference.summary =
                    SimpleDateFormat.getDateTimeInstance().format(lastFinishedWork.startDate)
            } else {
                preference.summary = null
            }
        }
    }

    private fun disableAccountSensitive(preferenceKey: String) {
        findPreference<Preference>(preferenceKey)?.apply {
            isEnabled = false
            setSummary(R.string.prefs_database_export_not_available_without_accounts)
        }
    }
}
