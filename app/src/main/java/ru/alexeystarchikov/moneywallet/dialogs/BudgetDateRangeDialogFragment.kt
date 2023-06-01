package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.widget.NumberPicker
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogBudgetDateRangeBinding
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.BudgetTypeTypeConverter
import java.text.DateFormatSymbols
import java.util.*
import kotlin.math.max
import kotlin.math.min

class BudgetDateRangeDialogFragment : DialogFragment() {
    private var mType: BudgetType? = null
    private var mDateStart = 0
    private var mDateEnd = 0
    private var mListener: ((Int, Int) -> Unit)? = null

    fun setOnSelectListener(listener: ((Int, Int) -> Unit)?) {
        mListener = listener
    }

    private fun raiseSelection(dateStart: Int, dateEnd: Int) {
        mListener?.invoke(dateStart, dateEnd)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogBudgetDateRangeBinding.inflate(layoutInflater)
        savedInstanceState ?: arguments
        mType = BudgetTypeTypeConverter.toEnum(
            (savedInstanceState
                ?: arguments)?.getInt(ARG_BUDGET_TYPE) ?: 0
        )
        mDateStart = (savedInstanceState ?: arguments)?.getInt(ARG_BUDGET_RANGE_START) ?: 0
        mDateEnd = (savedInstanceState ?: arguments)?.getInt(ARG_BUDGET_RANGE_END) ?: 0
        setupDialog(binding)
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                raiseSelection(mDateStart, mDateEnd)
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ARG_BUDGET_TYPE, BudgetTypeTypeConverter.toInt(mType!!))
        outState.putInt(ARG_BUDGET_RANGE_START, mDateStart)
        outState.putInt(ARG_BUDGET_RANGE_END, mDateEnd)
    }

    private fun setupDialog(binding: DialogBudgetDateRangeBinding) {
        binding.dateStart.minValue = 0
        binding.dateEnd.minValue = 0
        val dfs = DateFormatSymbols.getInstance(Locale.getDefault())
        when (mType) {
            BudgetType.Weekly -> {
                // DateFormatSymbols.weekdays array always starts with Sunday and zero index is empty
                // Need to rearrange it to start with Calendar.firstDayOfWeek
                val names = arrayOfNulls<String>(7)
                var dow = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
                for (i in 0..6) {
                    val idx = dow % 7
                    names[i] = dfs.weekdays[if (idx > 0) idx else 1]
                    ++dow
                }
                Log.d(
                    "budget",
                    "fdow=${Calendar.getInstance(Locale.getDefault()).firstDayOfWeek} dof=$dow"
                )
                Log.d("budget", "weekdays=[${dfs.weekdays.joinToString(", ") { "\"$it\"" }}]")
                Log.d("budget", "names=[${names.joinToString(", ") { "\"$it\"" }}]")
                Log.d("budget", "mDateStart=$mDateStart mDateEnd=$mDateEnd")
                binding.dateStart.maxValue = 6
                binding.dateStart.displayedValues = names
                binding.dateEnd.maxValue = 6
                binding.dateEnd.displayedValues = names
            }

            BudgetType.Monthly -> {
                val names = arrayOfNulls<String>(31)
                for (i in 0..30) {
                    names[i] = (i + 1).toString()
                }
                binding.dateStart.maxValue = 30
                binding.dateStart.displayedValues = names
                binding.dateEnd.maxValue = 30
                binding.dateEnd.displayedValues = names
            }

            else -> { //if (mType == BudgetType.Yearly) {
                binding.dateStart.maxValue = 11
                binding.dateStart.displayedValues = dfs.months
                binding.dateEnd.maxValue = 11
                binding.dateEnd.displayedValues = dfs.months
            }
        }
//        if (mType == BudgetType.Weekly) {
//            // Selected start/end values are always referencing days from 1 to 7 meaning from
//            // the first day of week, till the last one
//            // This value must be arranged
//            val fdow = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
//            val start = if (mDateStart == 1) 8 else mDateStart
//            val end = if (mDateEnd == 1) 8 else mDateEnd
//            binding.dateStart.value = if (fdow == Calendar.SUNDAY) {
//                start - fdow - 1
//            } else {
//                -start + fdow
//            }
//            binding.dateEnd.value = if (fdow == Calendar.SUNDAY) {
//                end - fdow - 1
//            } else {
//                -end + fdow
//            }
//            Log.d("budget", "start=$start end=$end")
//            Log.d("budget", "startValue=${binding.dateStart.value} endValue=${binding.dateEnd.value}")
//        } else {
//        }
        binding.dateStart.value = mDateStart - 1
        binding.dateEnd.value = mDateEnd - 1
        binding.dateStart.setOnValueChangedListener { _, _, newVal -> mDateStart = newVal + 1 }
        binding.dateEnd.setOnValueChangedListener { _, _, newVal -> mDateEnd = newVal + 1 }
    }

    companion object {
        private val ARG_BUDGET_TYPE =
            BudgetDateRangeDialogFragment::class.java.name + ".BUDGET_TYPE"
        private val ARG_BUDGET_RANGE_START =
            BudgetDateRangeDialogFragment::class.java.name + ".BUDGET_RANGE_START"
        private val ARG_BUDGET_RANGE_END =
            BudgetDateRangeDialogFragment::class.java.name + ".BUDGET_RANGE_END"

        fun newInstance(
            budgetType: BudgetType,
            dateStartValue: Int?,
            dateEndValue: Int?
        ): BudgetDateRangeDialogFragment {
            var dateStart = dateStartValue
            var dateEnd = dateEndValue
            if (dateStart == null || dateEnd == null) {
                dateStart = 1
                dateEnd = when (budgetType) {
                    BudgetType.Weekly -> {
                        7
                    }

                    BudgetType.Monthly -> {
                        31
                    }

                    else -> { //if (budgetType == BudgetType.Yearly) {
                        12
                    }
                }
            } else {
                when (budgetType) {
                    BudgetType.Weekly -> {
                        dateStart = min(max(1, dateStart), 7)
                        dateEnd = min(max(1, dateEnd), 7)
                    }

                    BudgetType.Monthly -> {
                        dateStart = min(max(1, dateStart), 31)
                        dateEnd = min(max(1, dateEnd), 31)
                    }

                    else -> { //if (budgetType == BudgetType.Yearly) {
                        dateStart = min(max(1, dateStart), 12)
                        dateEnd = min(max(1, dateEnd), 12)
                    }
                }
            }
            val fragment = BudgetDateRangeDialogFragment()
            fragment.arguments = Bundle().apply {
                putInt(ARG_BUDGET_TYPE, BudgetTypeTypeConverter.toInt(budgetType))
                putInt(ARG_BUDGET_RANGE_START, dateStart)
                putInt(ARG_BUDGET_RANGE_END, dateEnd)
            }
            return fragment
        }
    }
}
