package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionRecurringBinding
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.text.DateFormat
import java.text.DateFormatSymbols
import java.util.*
import kotlin.math.abs

class TransactionRecurringFragment : TransactionFragmentBase() {
    private var _binding: FragmentTransactionRecurringBinding? = null
    private val binding get() = _binding!!
    private lateinit var weekDaysNames: List<String>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionRecurringBinding.inflate(inflater, container, false)

        binding.template.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                templateSelected(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
        val dowAndwomListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                dayOfWeekOrWeekOfMonthSelected()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
        binding.singleDayOfWeek.onItemSelectedListener = dowAndwomListener
        binding.weekOfMonth.onItemSelectedListener = dowAndwomListener
        binding.businessDaysOnly.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setBusinessDaysOnly(
                isChecked
            )
        }
        binding.executeAutomatically.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setExecuteAutomatically(
                isChecked
            )
        }
        binding.generateNumber.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setGenerateNumber(
                isChecked
            )
        }
        //Template
        val templateAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line, arrayOf(
                getString(R.string.recurring_template_once),
                getString(R.string.recurring_template_every_day),
                getString(R.string.recurring_template_every_n_days),
                getString(R.string.recurring_template_every_day_of_week),
                getString(R.string.recurring_template_every_n_weeks),
                getString(R.string.recurring_template_every_day_of_month),
                getString(R.string.recurring_template_every_last_day_of_month),
                getString(R.string.recurring_template_every_n_moths),
                getString(R.string.recurring_template_every_day_of_year),
                getString(R.string.recurring_template_every_days_of_week),
                getString(R.string.recurring_template_every_some_day_of_week_of_month),
                getString(R.string.recurring_template_every_first_business_day_of_month),
                getString(R.string.recurring_template_every_last_business_day_of_month)
            )
        )
        binding.template.adapter = templateAdapter
        //Days of week
        val calendar = Calendar.getInstance(Locale.getDefault())
        val firstDayOfWeek = calendar.firstDayOfWeek
        val weekDays = DateFormatSymbols(Locale.getDefault()).weekdays
        weekDaysNames =
            weekDays.filterIndexed { index, _ -> index in (firstDayOfWeek..7) } + weekDays.filterIndexed { index, _ -> index in (1 until firstDayOfWeek) }
        binding.daysOfWeek.setItems(weekDaysNames)
        binding.daysOfWeek.listener = {
            var period = 0
            for (item in binding.daysOfWeek.selectedItems) {
                val i = weekDaysNames.indexOf(item.name)
                period = period or (1 shl i)
            }
            viewModel.repeatPeriod = if (period > 0) period else null
        }
//                .setListener<BaseMultiSelectSpinner> { selected: BooleanArray? ->
//                    if (selected != null) {
//                        var period = 0
//                        for (i in selected.indices) {
//                            if (selected[i]) {
//                                period = period or (1 shl i)
//                            }
//                        }
//                        viewModel.repeatPeriod = if (period > 0) period else null
//                    }
//                }
        //Day of week in month
        val singleDayOfWeekAdapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_list_item_activated_1
        )
        for (i in firstDayOfWeek..7) {
            singleDayOfWeekAdapter.add(weekDays[i])
        }
        for (i in 1 until firstDayOfWeek) {
            singleDayOfWeekAdapter.add(weekDays[i])
        }
        binding.singleDayOfWeek.adapter = singleDayOfWeekAdapter

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                //Repeat count
                launch {
                    binding.repeatCount.collectLatestChange { text ->
                        var count = 0
                        if (text.isNotEmpty()) {
                            try {
                                count = abs(text.toInt())
                            } catch (ignored: NumberFormatException) {
                            }
                        }
                        viewModel.setRepeatCount(if (count > 0) count else null)
                    }
                }
                //Repeat period
                launch {
                    binding.period.collectLatestChange { text ->
                        var period = 0
                        if (text.isNotEmpty()) {
                            try {
                                period = abs(text.toInt())
                            } catch (ignored: NumberFormatException) {
                            }
                        }
                        viewModel.repeatPeriod = if (period > 0) period else null
                    }
                }
                launch {
                    viewModel.date().collect {
                        binding.date.text = DateFormat.getDateInstance().format(it)
                    }
                }
                launch {
                    //Shifting back for 1 to match ScheduleType to position
                    viewModel.scheduleType()
                        .collect { binding.template.setSelection(it.getInt() - 1) }
                }
                launch {
                    viewModel.scheduleType().collect { scheduleType ->
                        val isPeriodical =
                            scheduleType === ScheduleType.EveryNDays || scheduleType === ScheduleType.EveryNWeeks || scheduleType === ScheduleType.EveryNMonths
                        val isRepeatable = scheduleType !== ScheduleType.Once
                        binding.periodLayout.visibility =
                            if (isPeriodical) View.VISIBLE else View.GONE
                        binding.daysOfWeekTitle.visibility =
                            if (scheduleType === ScheduleType.EveryDaysOfWeek) View.VISIBLE else View.GONE
                        binding.daysOfWeek.visibility =
                            if (scheduleType === ScheduleType.EveryDaysOfWeek) View.VISIBLE else View.GONE

                        //EverySomeDayOfWeekOfMonth
                        val everySomeDayOfWeekOfMonth =
                            if (scheduleType === ScheduleType.EverySomeDayOfWeekOfMonth) View.VISIBLE else View.GONE
                        binding.singleDayOfWeekTitle.visibility = everySomeDayOfWeekOfMonth
                        binding.singleDayOfWeek.visibility = everySomeDayOfWeekOfMonth
                        binding.weekOfMonthTitle.visibility = everySomeDayOfWeekOfMonth
                        binding.weekOfMonth.visibility = everySomeDayOfWeekOfMonth

                        //isRepeatable
                        binding.repeatCountLayout.visibility =
                            if (isRepeatable) View.VISIBLE else View.GONE
                        binding.businessDaysOnly.visibility =
                            if (scheduleType === ScheduleType.EveryFirstBankingDayOfMonth || scheduleType === ScheduleType.EveryLastBankingDayOfMonth || scheduleType === ScheduleType.Once) View.GONE else View.VISIBLE
                    }
                }
                launch {
                    viewModel.repeatCount().collect { text ->
                        val oldText = binding.repeatCount.text?.toString()
                        if (text != oldText) {
                            binding.repeatCount.setText(text)
                        }
                    }
                }
                launch {
                    viewModel.repeatPeriod().collect { text ->
                        val oldText = binding.period.text?.toString()
                        if (text != oldText) {
                            binding.period.setText(text)
                            val period = viewModel.repeatPeriod
                            if (period != null) {
                                binding.daysOfWeek.setSelection(
                                    (0..6).map {
                                        val shift = 1 shl it
                                        if (viewModel.repeatPeriod!! and shift != 0)
                                            this@TransactionRecurringFragment.weekDaysNames[it]
                                        else
                                            ""
                                    }.filter { it.isNotBlank() })
                                val dayOfWeek = (period and 0xFF) % 7
                                val weekPosition = period shr 8 and 0xFF
                                binding.singleDayOfWeek.setSelection(dayOfWeek)
                                binding.weekOfMonth.setSelection(weekPosition)
                            }
                        }
                    }
                }
                launch {
                    viewModel.businessDaysOnly().collect { binding.businessDaysOnly.isChecked = it }
                }
                launch {
                    viewModel.executeAutomatically()
                        .collect { binding.executeAutomatically.isChecked = it }

                }
                launch {
                    viewModel.generateNumber().collect { binding.generateNumber.isChecked = it }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun templateSelected(pos: Int) {
        //Shifting forward for 1 to match ScheduleType to position
        //ScheduleType starts from None value, but the list shows items from Once, which has value 1
        val scheduleType = ScheduleType.fromInt(pos + 1)
        viewModel.setScheduleType(scheduleType)
    }

    private fun dayOfWeekOrWeekOfMonthSelected() {
        val dayOfWeek = binding.singleDayOfWeek.selectedItemPosition
        val weekPosition = binding.weekOfMonth.selectedItemPosition
        val repeatPeriod = dayOfWeek % 7 and 0xFF + (weekPosition and 0xFF shr 8)
        viewModel.repeatPeriod = if (repeatPeriod > 0) repeatPeriod else null
    }

    companion object {
        fun newInstance(): TransactionRecurringFragment {
            return TransactionRecurringFragment()
        }
    }
}
