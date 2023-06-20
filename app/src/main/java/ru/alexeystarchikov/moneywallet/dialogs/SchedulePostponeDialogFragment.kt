package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.CalendarView
import android.widget.RadioGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogSchedulePostponeBinding
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class SchedulePostponeDialogFragment : DialogFragment() {
    private var listener: ((Date) -> Unit)? = null
    private lateinit var selectedDate: Date

    @Inject
    lateinit var timeService: TimeService

    fun setListener(listener: ((Date) -> Unit)?) {
        this.listener = listener
    }

    private fun raisePostpone(date: Date) =
        listener?.invoke(date)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogSchedulePostponeBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.schedule_postpone_title)
            .setCancelable(true)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val id = binding.radioGroup.checkedRadioButtonId
                if (id > 0) {
                    raisePostpone(selectedDate)
                    dialogInterface.dismiss()
                }
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
            .setView(binding.root)
            .create()
        dialog.setOnShowListener {
            val button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            button.isEnabled = false
            binding.calendarView.visibility = View.GONE
        }
        setupDialog(dialog, binding, savedInstanceState ?: arguments)
        return dialog
    }

    private fun setupDialog(
        mDialog: AlertDialog,
        binding: DialogSchedulePostponeBinding,
        bundle: Bundle?
    ) {
        val currentDate =
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                bundle?.getSerializable(ARG_DATE, Date::class.java)
            else
                bundle?.getSerializable(ARG_DATE) as? Date)
                ?: timeService.getCurrent().time
        selectedDate = currentDate
        binding.radioGroup.clearCheck()
        binding.radioGroup.setOnCheckedChangeListener { group: RadioGroup, _: Int ->
            val button = mDialog.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = true
            }
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = currentDate
            if (group.checkedRadioButtonId == R.id.custom) {
                binding.calendarView.visibility = View.VISIBLE
                calendar.time = Date(binding.calendarView.date)
            } else {
                binding.calendarView.visibility = View.GONE
                when (group.checkedRadioButtonId) {
                    R.id.one_day -> calendar.add(Calendar.DATE, 1)
                    R.id.three_days -> calendar.add(Calendar.DATE, 3)
                    R.id.week -> calendar.add(Calendar.DATE, 7)
                }
            }
            selectedDate = calendar.time
        }
        binding.calendarView.minDate = Calendar.getInstance(Locale.getDefault()).timeInMillis
        binding.calendarView.date = currentDate.time
        binding.calendarView.visibility = View.GONE
        binding.calendarView.setOnDateChangeListener { _: CalendarView?, year: Int, month: Int, dayOfMonth: Int ->
            if (binding.radioGroup.checkedRadioButtonId == R.id.custom) {
                val calendar = Calendar.getInstance(Locale.getDefault())
                calendar[year, month] = dayOfMonth
                selectedDate = calendar.time
            }
        }
    }

    companion object {
        private val ARG_DATE = SchedulePostponeDialogFragment::class.java.simpleName + ".DATE"
        fun newInstance(date: Date?): SchedulePostponeDialogFragment {
            val fragment = SchedulePostponeDialogFragment()
            val args = Bundle()
            args.putSerializable(ARG_DATE, date)
            fragment.arguments = args
            return fragment
        }
    }
}
