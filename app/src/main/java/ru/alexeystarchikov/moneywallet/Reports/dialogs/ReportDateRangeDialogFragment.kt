package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.*
import android.widget.AdapterView.OnItemSelectedListener
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportsDateRangeBinding
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import java.text.DateFormat
import java.util.*
import javax.inject.Inject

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
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel = ViewModelProvider(requireActivity(), mViewModelFactory)
            .get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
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
                mDateRange = ReportDateRange.values()[position]
                updateDateInputs()
            }

            override fun onNothingSelected(adapterView: AdapterView<*>?) {}
        }
        setupDateInput()
        updateDateInputs()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDateInput() {
        binding.dateRangeStart.isClickable = true
        val dateListener = View.OnClickListener {
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = mDates[0]!!
            val datePickerDialog = DatePickerDialog(
                requireContext(),
                { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                    val calendar1 = Calendar.getInstance(Locale.getDefault())
                    calendar1.resetTime()
                    calendar1[Calendar.YEAR] = year
                    calendar1[Calendar.MONTH] = month
                    calendar1[Calendar.DAY_OF_MONTH] = dayOfMonth
                    binding.dateRangeStart.text =
                        DateFormat.getDateInstance().format(calendar1.time)
                    mDates[0] = calendar1.time
                },
                calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
            )
            datePickerDialog.show()
        }
        binding.dateRangeStart.setOnClickListener(dateListener)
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
        binding.dateRangeEnd.isClickable = true
        val endDateListener = View.OnClickListener {
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = mDates[1]!!
            val datePickerDialog = DatePickerDialog(
                requireContext(),
                { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                    val calendar1 = Calendar.getInstance(Locale.getDefault())
                    calendar1.resetTime()
                    calendar1[Calendar.YEAR] = year
                    calendar1[Calendar.MONTH] = month
                    calendar1[Calendar.DAY_OF_MONTH] = dayOfMonth
                    calendar1.add(Calendar.DATE, 1)
                    calendar1.add(Calendar.MILLISECOND, -1)
                    binding.dateRangeEnd.text = DateFormat.getDateInstance().format(calendar1.time)
                    mDates[1] = calendar1.time
                },
                calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
            )
            datePickerDialog.show()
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
