package ru.alexeystarchikov.moneywallet.Preferences

import android.annotation.SuppressLint
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.resetTime
import androidx.preference.PreferenceDialogFragmentCompat
import javax.inject.Inject
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import android.widget.TextView
import android.os.Bundle
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.DataExport.ExcelDataExporter
import com.microsoft.appcenter.crashes.Crashes
import android.content.DialogInterface
import android.content.Intent
import androidx.core.content.FileProvider
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment
import android.app.DatePickerDialog
import android.view.MotionEvent
import android.os.Build
import android.text.format.DateFormat
import android.util.Log
import android.view.View
import android.widget.DatePicker
import androidx.appcompat.app.AlertDialog
import io.reactivex.rxjava3.core.Observable
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefExportExcelBinding
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.io.File
import java.io.FileOutputStream
import java.lang.Exception
import java.text.SimpleDateFormat
import java.util.*

class DatabaseExcelExportPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var allAccounts = false
    private var account: Account? = null
    private var startDate: Date? = null
    private var endDate: Date? = null
    private var _binding: DialogPrefExportExcelBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        allAccounts = true
        account = database.accountDao.all()[0]
        val calendar = Calendar.getInstance(Locale.getDefault())
        if (!database.transactionDao.noTransactions()) calendar.time = database.transactionDao.minDate!!
        resetTime(calendar)
        startDate = calendar.time
        if (!database.transactionDao.noTransactions()) calendar.time = database.transactionDao.maxDate!!
        resetTime(calendar)
        endDate = calendar.time
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onBindDialogView(dialogView: View?) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefExportExcelBinding.bind(dialogView!!)
        binding.allAccounts.isChecked = allAccounts
        binding.allAccounts.setOnCheckedChangeListener { _, isChecked -> allAccountsChanged(isChecked) }
        binding.accountInclude.account.text = account?.name
        RxView.clickEvents(binding.accountInclude.account)
                .doOnNext { accountClick() }
                .subscribe()
        val dateFormat = DateFormat.getDateFormat(activity)
        binding.startDate.text = dateFormat.format(startDate!!)
        binding.endDate.text = dateFormat.format(endDate!!)
        RxView.clickEvents(binding.fieldsOrder)
                .doOnNext { fieldsOrderClick() }
                .subscribe()
        Observable.merge(
                RxView.clickEvents(binding.startDate),
                RxView.clickEvents(binding.endDate)
        )
                .doOnNext { dateClick(it) }
                .subscribe()
        binding.startDate.setOnTouchListener { v, event -> dateTimeTouch(v as TextView, event) }
        binding.endDate.setOnTouchListener { v, event -> dateTimeTouch(v as TextView, event) }
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (!positiveResult || activity == null) return
        val exportFolder = File(requireActivity().filesDir.path + "/exports")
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
        val filename = (if (allAccounts) "MoneyWallet " + SimpleDateFormat("dd-MM-yyyy HH-mm-ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).time) else account!!.name) + ".xlsx"
        try {
            val os = FileOutputStream(exportFolder.path + "/" + filename)
            val exporter = ExcelDataExporter(activity, database)
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = endDate!!
            calendar.add(Calendar.DATE, 1)
            if (allAccounts) exporter.exportAllAccounts(startDate, calendar.time, os) else exporter.exportSingleAccount(startDate, calendar.time, account!!.id, os)
        } catch (e: Exception) {
            val dateFormat = DateFormat.getDateFormat(activity)
            val properties: Map<String, String> = hashMapOf(
                    "Source" to "ExcelExport",
                    "AllAccounts" to java.lang.Boolean.toString(allAccounts),
                    "startDate" to dateFormat.format(startDate!!),
                    "endDate" to dateFormat.format(endDate!!),
                    "Filename" to filename
            )
            Crashes.trackError(e, properties, null)
            AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.prefs_database_export_excel_title)
                    .setMessage(getString(R.string.prefs_database_export_excel_error, e.message))
                    .setPositiveButton(R.string.dialog_contact_support) { _: DialogInterface?, _: Int ->
                        val emailIntent = Intent(Intent.ACTION_SENDTO)
                        emailIntent.type = "plain/text"
                        emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("wp7apps@mail.ru"))
                        emailIntent.putExtra(Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME))
                        emailIntent.putExtra(Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s\nError while Excel export (%s)", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL, e.message))
                        startActivity(Intent.createChooser(emailIntent, "Send email..."))
                    }
                    .setNegativeButton(R.string.dialog_ignore, null)
                    .create()
                    .show()
            return
        }
        val file = File(exportFolder, filename)
        val shareIntent = Intent()
        shareIntent.action = Intent.ACTION_SEND
        shareIntent.type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        shareIntent.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(requireActivity(), BuildConfig.APPLICATION_ID, file))
        startActivity(Intent.createChooser(shareIntent, resources.getText(R.string.prefs_database_export_excel_select_target_title)))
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
        AccountSelectionDialogFragment.select(parentFragmentManager, account)
                .doOnSuccess { x: Account ->
                    account = x
                    binding.accountInclude.account.text = x.name
                }
                .subscribe()
    }

    private fun fieldsOrderClick() {
        CsvFieldsOrderDialogFragment().show(requireActivity().supportFragmentManager, "ExcelExportFieldsOrder")
    }

    private fun dateClick(v: View) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = if (v.id == R.id.start_date) startDate!! else endDate!!
        DatePickerDialog(requireContext(),
                { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                    val calendar2 = Calendar.getInstance(Locale.getDefault())
                    calendar.time = if (v.id == R.id.start_date) startDate!! else endDate!!
                    calendar2[Calendar.YEAR] = year
                    calendar2[Calendar.MONTH] = month
                    calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                    if (v.id == R.id.start_date) {
                        startDate = calendar2.time
                    } else {
                        endDate = calendar2.time
                    }
                    val dateFormat = DateFormat.getDateFormat(activity)
                    binding.startDate.text = dateFormat.format(startDate!!)
                    binding.endDate.text = dateFormat.format(endDate!!)
                },
                calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
        ).show()
    }

    private fun dateTimeTouch(v: TextView, event: MotionEvent): Boolean {
        val DRAWABLE_LEFT = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= drawables[DRAWABLE_LEFT].bounds.width()) {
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
