package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import androidx.preference.PreferenceDialogFragmentCompat
import javax.inject.Inject
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import android.widget.TextView
import android.os.Bundle
import ru.alexeystarchikov.moneywallet.dataExport.ExcelDataExporter
import android.content.DialogInterface
import android.content.Intent
import androidx.core.content.FileProvider
import ru.alexeystarchikov.moneywallet.dialogs.AccountSelectionDialogFragment
import android.content.pm.PackageManager
import android.net.Uri
import android.view.MotionEvent
import android.os.Build
import android.text.format.DateFormat
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefExportExcelBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Account
import java.io.File
import java.io.FileOutputStream
import java.lang.Exception
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.*

@AndroidEntryPoint
class DatabaseExcelExportPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var allAccounts = false
    private var account: Account? = null
    private lateinit var startDate: Date
    private lateinit var endDate: Date
    private var _binding: DialogPrefExportExcelBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        allAccounts = true
        account = database.accountDao.all()[0]
        val calendar = Calendar.getInstance(Locale.getDefault())
        if (!database.transactionDao.noTransactions()) calendar.time =
            database.transactionDao.minDate()!!
        calendar.resetTime()
        startDate = calendar.time
        if (!database.transactionDao.noTransactions()) calendar.time =
            database.transactionDao.maxDate()!!
        calendar.resetTime()
        endDate = calendar.time
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onBindDialogView(dialogView: View) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefExportExcelBinding.bind(dialogView)
        binding.allAccounts.setOnCheckedChangeListener { _, isChecked ->
            allAccountsChanged(
                isChecked
            )
        }
        binding.allAccounts.isChecked = allAccounts
        binding.accountInclude.account.text = account?.name
        binding.accountInclude.account.setOnClickListener { accountClick() }
        val dateFormat = DateFormat.getDateFormat(activity)
        binding.startDate.text = dateFormat.format(startDate)
        binding.endDate.text = dateFormat.format(endDate)
        binding.fieldsOrder.setOnClickListener { fieldsOrderClick() }
        binding.startDate.setOnClickListener { v -> dateClick(v) }
        binding.endDate.setOnClickListener { v -> dateClick(v) }
        binding.startDate.setOnTouchListener { v, event -> dateTimeTouch(v as TextView, event) }
        binding.endDate.setOnTouchListener { v, event -> dateTimeTouch(v as TextView, event) }
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (!positiveResult || activity == null) return

        val exportFolder = File(requireContext().filesDir.path + "/exports")
        if (!exportFolder.exists()) {
            if (!exportFolder.mkdir()) {
                return
            }
        } else {
            val files = exportFolder.listFiles()
            if (files != null) {
                for (file in files) {
                    if (!file.delete()) {
                        Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                    }
                }
            }
        }
        val filename = (if (allAccounts) "MoneyWallet " + SimpleDateFormat(
            "dd-MM-yyyy HH-mm-ss",
            Locale.getDefault()
        ).format(Calendar.getInstance(Locale.getDefault()).time) else account!!.name) + ".xls"
        val exportJob = Job()
        val exportSnackbar = Snackbar.make(
            requireActivity().findViewById<View>(android.R.id.content).rootView,
            if (allAccounts) getString(R.string.prefs_database_export_excel_progress_all) else getString(
                R.string.prefs_database_export_excel_progress_single_account,
                account!!.name
            ),
            Snackbar.LENGTH_INDEFINITE
        )
            .setAction(R.string.dialog_cancel) { exportJob.cancel() }
        (exportSnackbar.view.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)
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
        exportSnackbar.show()
        CoroutineScope(Dispatchers.IO + exportJob).launch {
            try {
                FileOutputStream(exportFolder.path + "/" + filename).use { os ->
                    val exporter =
                        ExcelDataExporter(ExportField.getFieldsOrder(requireContext()), database)
                    val calendar = Calendar.getInstance(Locale.getDefault())
                    calendar.time = endDate
                    calendar.add(Calendar.DATE, 1)
                    if (allAccounts)
                        exporter.exportAllAccounts(startDate, calendar.time, os, exportJob)
                    else
                        exporter.exportSingleAccount(
                            startDate,
                            calendar.time,
                            account!!.id,
                            os,
                            exportJob
                        )
                }
            } catch (e: Exception) {
                exportSnackbar.dismiss()
                val dateFormat = DateFormat.getDateFormat(activity)
                val properties = mutableMapOf(
                    "Source" to "ExcelExport",
                    "AllAccounts" to java.lang.Boolean.toString(allAccounts),
                    "startDate" to dateFormat.format(startDate),
                    "endDate" to dateFormat.format(endDate),
                    "Filename" to filename
                )
                CrashesHelper.logError(e, properties, null)
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.prefs_database_export_excel_title)
                    .setMessage(getString(R.string.prefs_database_export_excel_error, e.message))
                    .setPositiveButton(R.string.dialog_contact_support) { _: DialogInterface?, _: Int ->
                        val emailIntent = Intent(Intent.ACTION_SENDTO)
                        emailIntent.data = Uri.parse("mailto:")
                        emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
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
                                e.message
                            )
                        )
                        startActivity(Intent.createChooser(emailIntent, "Send email..."))
                    }
                    .setNegativeButton(R.string.dialog_ignore, null)
                    .create()
                    .show()
                exportJob.cancel()
            } finally {
                exportSnackbar.dismiss()
                if (exportJob.isCancelled)
                    File(filename).delete()
            }
            if (exportJob.isActive) {
                val file = File(exportFolder, filename)
                val uri =
                    FileProvider.getUriForFile(
                        requireContext(),
                        "${BuildConfig.APPLICATION_ID}.provider",
                        file
                    )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.ms-excel"
                    putExtra(Intent.EXTRA_STREAM, uri)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    requireContext().getString(R.string.prefs_database_export_excel_select_target_title)
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val resInfoList = requireContext().packageManager
                    .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
                for (resolveInfo in resInfoList) {
                    val packageName = resolveInfo.activityInfo.packageName
                    requireContext().grantUriPermission(
                        packageName,
                        uri,
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                requireContext().startActivity(chooser)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun allAccountsChanged(flag: Boolean) {
        allAccounts = flag
        binding.accountInclude.root.visibility = if (allAccounts) View.GONE else View.VISIBLE
    }

    private fun accountClick() {
        lifecycleScope.launch {
            AccountSelectionDialogFragment.select(parentFragmentManager, account)
                .collect {
                    account = it
                    binding.accountInclude.account.text = it.name
                }
        }
    }

    private fun fieldsOrderClick() {
        CsvFieldsOrderDialogFragment().show(
            requireActivity().supportFragmentManager,
            "ExcelExportFieldsOrder"
        )
    }

    private fun dateClick(v: View) {
        val date = if (v.id == R.id.start_date) startDate else endDate
        var millis = date.time
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.timeInMillis = millis

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val local = LocalDateTime.of(
                calendar[Calendar.YEAR],
                calendar[Calendar.MONTH] + 1,
                calendar[Calendar.DATE],
                0,
                0
            )
            millis = local.atZone(ZoneId.ofOffset("UTC", ZoneOffset.UTC)).toInstant().toEpochMilli()
        }
        MaterialDatePicker.Builder.datePicker()
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setSelection(millis)
            .build()
            .apply {
                addOnPositiveButtonClickListener { dateInMillis ->
                    val newCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                    newCalendar.timeInMillis = dateInMillis
                    calendar[Calendar.YEAR] = newCalendar[Calendar.YEAR]
                    calendar[Calendar.MONTH] = newCalendar[Calendar.MONTH]
                    calendar[Calendar.DATE] = newCalendar[Calendar.DATE]

                    if (v.id == R.id.start_date) {
                        startDate = calendar.time
                    } else {
                        endDate = calendar.time
                    }
                    val dateFormat = DateFormat.getDateFormat(activity)
                    binding.startDate.text = dateFormat.format(startDate)
                    binding.endDate.text = dateFormat.format(endDate)
                }
            }
            .show(parentFragmentManager, "ExcelExportDate")
    }

    private fun dateTimeTouch(v: TextView, event: MotionEvent): Boolean {
        val DRAWABLE_LEFT = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= (drawables[DRAWABLE_LEFT]?.bounds?.width() ?: 0)) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }

    companion object {
        fun newInstance(key: String?): DatabaseExcelExportPreferenceDialogFragmentCompat {
            val fragment = DatabaseExcelExportPreferenceDialogFragmentCompat()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}
