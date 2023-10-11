package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.*
import android.widget.AdapterView.OnItemSelectedListener
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.databinding.DialogReportsDateRangeBinding
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import java.text.DateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class ReportDateRangeDialogFragment : DialogFragment() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mViewModel: CustomReportViewModel? = null
    private var mDateRange: ReportDateRange = ReportDateRange.Months1
    private val mDates = arrayOfNulls<Date>(2)
    private var mOnApply: (() -> Unit)? = null
    private var _binding: DialogReportsDateRangeBinding? = null
    private val binding get() = _binding!!

    fun setOnApply(listener: (() -> Unit)?) {
        mOnApply = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            mViewModel =
                ViewModelProvider(requireActivity(), mViewModelFactory)[presenter.ReportType]
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportsDateRangeBinding.inflate(layoutInflater)
        mDateRange = mViewModel!!.dateRange
        val calendar = Calendar.getInstance(Locale.getDefault())
        mDates[0] = calendar.time
        mDates[1] = calendar.time
        mViewModel!!.getDates(mDates)
        setupDialog()
        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.report_settings_dates)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                mViewModel!!.dateRange = mDateRange
                if (mDateRange == ReportDateRange.Custom) {
                    mViewModel!!.configuration.setDates(mDates)
                }
                dialogInterface.dismiss()
                mOnApply?.invoke()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
            .setView(binding.root)
            .create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog() {
        val adapter = ArrayAdapter(
            requireActivity(), android.R.layout.simple_list_item_1, arrayOf(
                getString(R.string.report_settings_dates_month1),
                getString(R.string.report_settings_dates_prev_month),
                getString(R.string.report_settings_dates_months3),
                getString(R.string.report_settings_dates_half_year),
                getString(R.string.report_settings_dates_year),
                getString(R.string.report_settings_dates_fiscal_year),
                getString(R.string.report_settings_dates_custom),
                getString(R.string.report_settings_dates_all_the_time)
            )
        )
        binding.dateRangeType.adapter = adapter
        binding.dateRangeType.setSelection(mDateRange.ordinal)
        binding.dateRangeType.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(
                adapterView: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                mDateRange = ReportDateRange.entries[position]
                updateDateInputs()
            }

            override fun onNothingSelected(adapterView: AdapterView<*>?) {}
        }
        setupDateInput()
        updateDateInputs()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDateInput() {
        val startDateListener = View.OnClickListener {
            var millis = mDates[0]!!.time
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
                millis =
                    local.atZone(ZoneId.ofOffset("UTC", ZoneOffset.UTC)).toInstant().toEpochMilli()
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
                        binding.dateRangeStart.text =
                            DateFormat.getDateInstance().format(calendar.time)
                        mDates[0] = calendar.time
                    }
                }
                .show(parentFragmentManager, "ReportStartDate")
        }
        binding.dateRangeStart.setOnClickListener(startDateListener)
        binding.dateRangeStart.setOnTouchListener { v: View, motionEvent: MotionEvent ->
            val drawableLeft = 0
            //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
            val drawables = binding.dateRangeStart.compoundDrawables
            return@setOnTouchListener if (drawables.isNotEmpty() && motionEvent.action == MotionEvent.ACTION_UP) {
                if (motionEvent.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                    v.callOnClick()
                    true
                } else {
                    v.performClick()
                }
            } else false
        }

        val endDateListener = View.OnClickListener {
            var millis = mDates[1]!!.time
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
                millis =
                    local.atZone(ZoneId.ofOffset("UTC", ZoneOffset.UTC)).toInstant().toEpochMilli()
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
                        binding.dateRangeEnd.text =
                            DateFormat.getDateInstance().format(calendar.time)
                        mDates[1] = calendar.time
                    }
                }
                .show(parentFragmentManager, "ReportEndDate")
        }
        binding.dateRangeEnd.setOnClickListener(endDateListener)
        binding.dateRangeEnd.setOnTouchListener { v: View, motionEvent: MotionEvent ->
            val drawableLeft = 0
            //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
            val drawables = binding.dateRangeEnd.compoundDrawables
            return@setOnTouchListener if (drawables.isNotEmpty() && motionEvent.action == MotionEvent.ACTION_UP) {
                if (motionEvent.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                    v.callOnClick()
                    true
                } else {
                    v.performClick()
                }
            } else false
        }
    }

    private fun updateDateInputs() {
        if (mDates[0] == null || mDates[1] == null) {
            return
        }
        val visible = mDateRange == ReportDateRange.Custom
        binding.dateRangeStart.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) {
            binding.dateRangeStart.text = DateFormat.getDateInstance().format(mDates[0]!!)
        }
        binding.dateRangeEnd.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) {
            binding.dateRangeEnd.text = DateFormat.getDateInstance().format(mDates[1]!!)
        }
    }
}
