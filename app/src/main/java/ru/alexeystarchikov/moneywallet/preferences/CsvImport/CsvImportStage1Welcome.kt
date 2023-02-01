package ru.alexeystarchikov.moneywallet.preferences.CsvImport

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportWelcomeBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.io.FileNotFoundException

@AndroidEntryPoint
class CsvImportStage1Welcome : FragmentBase() {
    private val mViewModel by activityViewModels<CsvImportViewModel>()

    private var _binding: FragmentCsvImportWelcomeBinding? = null
    private val binding get() = _binding!!

    private var importContentObserver: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            importCsvDataFromUri(
                uri
            )
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportWelcomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.selectCsvFile.setOnClickListener {
            importContentObserver.launch("text/*")//*/* }
        }
    }

    override fun onDestroy() {
        importContentObserver.unregister()
        super.onDestroy()
    }

    private fun importCsvDataFromUri(uri: Uri?) {
        if (uri == null)
            return

        try {
            requireActivity().contentResolver.openInputStream(uri).use { inputStream ->
                mViewModel.inputStream = inputStream!!
//                val importJob = Job()
//                val importSnackbar = Snackbar.make(
//                    requireActivity().findViewById<View>(android.R.id.content).rootView,
//                    getString(R.string.prefs_database_import_from_csv_progress),
//                    Snackbar.LENGTH_INDEFINITE
//                )
//                    .setAction(R.string.dialog_cancel) { importJob.cancel() }
//                (importSnackbar.view.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)
//                    ?.apply {
//                        addView(
//                            ProgressBar(context).also {
//                                it.layoutParams = ViewGroup.LayoutParams(
//                                    ViewGroup.LayoutParams.WRAP_CONTENT,
//                                    ViewGroup.LayoutParams.MATCH_PARENT
//                                )
//                                it.foregroundGravity = Gravity.CENTER_VERTICAL
//                            },
//                            0
//                        )
//                    }
//                importSnackbar.show()
//
////                val handler = CoroutineExceptionHandler { _, throwable ->
////                    importSnackbar.dismiss()
////                    CrashesHelper.logError(throwable, "CSV import")
////
////                    AlertDialog.Builder(requireContext())
////                        .setTitle(R.string.prefs_database_import_from_csv_title)
////                        .setMessage(
////                            getString(
////                                R.string.prefs_database_export_excel_error,
////                                throwable.message ?: throwable.toString()
////                            )
////                        )
////                        .setPositiveButton(R.string.dialog_contact_support) { _: DialogInterface?, _: Int ->
////                            val emailIntent = Intent(Intent.ACTION_SENDTO)
////                            emailIntent.type = "plain/text"
////                            emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("your@email.com"))
////                            emailIntent.putExtra(
////                                Intent.EXTRA_SUBJECT,
////                                String.format(
////                                    "#MoneyWallet %s support request",
////                                    BuildConfig.VERSION_NAME
////                                )
////                            )
////                            emailIntent.putExtra(
////                                Intent.EXTRA_TEXT,
////                                String.format(
////                                    Locale.getDefault(),
////                                    "App %s\nAndroid %s SDK%d Platform %s\n%s, %s\nError while Excel export (%s)",
////                                    BuildConfig.VERSION_NAME,
////                                    Build.VERSION.RELEASE,
////                                    Build.VERSION.SDK_INT,
////                                    BuildConfig.FLAVOR,
////                                    Build.MANUFACTURER,
////                                    Build.MODEL,
////                                    throwable.message ?: throwable.toString()
////                                )
////                            )
////                            startActivity(Intent.createChooser(emailIntent, "Send email..."))
////                        }
////                        .setNegativeButton(R.string.dialog_ignore, null)
////                        .create()
////                        .show()
////                    importJob.cancel()
////                }
//                try {
//                    CsvDataImporter().importData(mDatabase, inputStream!!, importJob)
//                } catch (e: Throwable) {
//                    importSnackbar.dismiss()
//                    CrashesHelper.logError(e, "CSV import")
//
//                    AlertDialog.Builder(requireContext())
//                        .setTitle(R.string.prefs_database_import_from_csv_title)
//                        .setMessage(
//                            getString(
//                                R.string.prefs_database_export_excel_error,
//                                e.message ?: e.toString()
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
//                                    e.message ?: e.toString()
//                                )
//                            )
//                            startActivity(Intent.createChooser(emailIntent, "Send email..."))
//                        }
//                        .setNegativeButton(R.string.dialog_ignore, null)
//                        .create()
//                        .show()
//                    importJob.cancel()
//                }
////                CoroutineScope(Dispatchers.IO + importJob).launch(handler) {
////                    CsvDataImporter().importData(mDatabase, inputStream!!, importJob)
////                }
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
}
