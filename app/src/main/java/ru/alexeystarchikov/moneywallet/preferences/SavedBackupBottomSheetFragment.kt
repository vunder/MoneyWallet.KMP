package ru.alexeystarchikov.moneywallet.preferences

import android.app.Activity
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.Encryption
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.SavedBackupMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.io.File
import javax.inject.Inject
import javax.inject.Named


class SavedBackupBottomSheetFragment private constructor() : BottomSheetDialogFragment() {
    private lateinit var folder: File
    private val filename
        get() = arguments?.getString(ARG_FILENAME) ?: ""
    private var filesUpdatedHandler: (() -> Unit)? = null

    @Inject
    @Named("OneDrive")
    lateinit var authenticator: MSALWrapper

    fun setFilesUpdatedHandler(handler: (() -> Unit)?) {
        filesUpdatedHandler = handler
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        folder = File(requireContext().filesDir.path + "/Copies")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = SavedBackupMenuBinding.inflate(inflater, container, false)

        binding.filename.text = filename
        binding.backup.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                upload(encrypt = true)
                dismissAllowingStateLoss()
            }
        }
        binding.upload.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                upload()
                dismissAllowingStateLoss()
            }
        }
        binding.delete.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.prefs_database_saved_backups_file_delete_title)
                    .setMessage(
                        getString(
                            R.string.prefs_database_saved_backups_file_delete_message,
                            filename
                        )
                    )
                    .setPositiveButton(R.string.prefs_database_saved_backups_file_delete_yes) { _, _ ->
                        deleteFile()
                        filesUpdatedHandler?.invoke()
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
                dismissAllowingStateLoss()
            }
        }

        return binding.root
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    fun upload(encrypt: Boolean = false) {
        val activity = requireActivity()
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.prefs_database_backup_select_target_title)
            .setSingleChoiceItems(
                R.array.prefs_database_backup_target,
                -1
            ) { dialogInterface: DialogInterface, what: Int ->
                val backupFolder = File(activity.filesDir.path + "/backups")
                if (!backupFolder.exists()) {
                    if (!backupFolder.mkdir()) {
                        deleteFile()
                        return@setSingleChoiceItems
                    }
                } else {
                    backupFolder.listFiles()?.forEach { file ->
                        if (!file.delete()) {
                            Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                        }
                    }
                }

                val inputFile = File(folder, filename)
                val outputFile = File(backupFolder, filename)
                if (encrypt) {
                    try {
                        inputFile.inputStream().use { inputStream ->
                            outputFile.outputStream().use { outputStream ->
                                val processed = Encryption.encrypt(inputStream, outputStream)
                                if (!processed) {
                                    Toast.makeText(
                                        activity,
                                        "Error while preparing database backup for other app",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    deleteFile()
                                    return@setSingleChoiceItems
                                }
                            }
                        }
                    } catch (e: Exception) {
                        CrashesHelper.logError(e, "SavedBackupBottomSheetFragment.backupToOtherApp")
                        deleteFile()
                        return@setSingleChoiceItems
                    }
                }

                if (what == 0) {
                    backupToOneDrive(activity, outputFile.path)
                } else {
                    backupToOtherApp(activity, outputFile)
                }

                deleteFile()
                dialogInterface.dismiss()
            }
            .create()
            .show()
    }

    private fun backupToOneDrive(activity: Activity, filename: String) {
        lifecycleScope.launch {
            if (initOneDrive(activity)) {
                BackupWorker.launchOnce(activity, filename, authenticator.authHeader)
            }
        }
    }

    private fun backupToOtherApp(activity: Activity, file: File) {
        val uri =
            FileProvider.getUriForFile(activity, "${BuildConfig.APPLICATION_ID}.provider", file)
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
            activity.getString(R.string.prefs_database_backup_select_target_title)
        )
        val resInfoList = activity.packageManager
            .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            activity.grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        activity.startActivity(chooser)
    }

    private fun deleteFile() {
        File(folder, filename).delete()
    }

    private suspend fun initOneDrive(activity: Activity): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(activity, true)
        CoroutineScope(Dispatchers.IO + Job()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch {
                    channel.send(false)
                }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    companion object {
        private const val ARG_FILENAME = "FILENAME"

        fun newInstance(filename: String) =
            SavedBackupBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_FILENAME, filename)
                }
            }
    }
}
