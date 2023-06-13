package ru.alexeystarchikov.moneywallet.accounts

import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.DepositExtrasEditViewModel
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDepositBinding
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class DepositEditFragment : FragmentBase() {
    @Inject
    lateinit var timeService: TimeService

    private val _viewModel: DepositExtrasEditViewModel by viewModels()
    private val _mainViewModel: AccountEditViewModel by activityViewModels()
    private var _binding: FragmentAccountEditDepositBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditDepositBinding.inflate(inflater, container, false)
        binding.accountInterestRate.setOnClickListener { interestRateClick() }
        binding.startDate.setOnClickListener { startDateClick() }
        binding.startDate.setOnTouchListener { v, e -> dateTouch(v as TextView, e) }
        binding.endDate.setOnClickListener { endDateClick() }
        binding.endDate.setOnTouchListener { v, e -> dateTouch(v as TextView, e) }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    _mainViewModel.additionalInfo().collectLatest(_viewModel::setAdditionalInfo)
                }
                launch {
                    _viewModel.info.collectLatest(_mainViewModel::setAdditionalInfo)
                }
                launch {
                    _viewModel.interestRateFlow.collectLatest {
                        binding.accountInterestRate.text = String.format(
                            Locale.getDefault(),
                            "%.${_mainViewModel.currency!!.digits}f%%",
                            it
                        )
                    }
                }
                launch {
                    _viewModel.startDateFlow.collectLatest {
                        val dateFormat = DateFormat.getDateFormat(requireContext())
                        binding.startDate.text = dateFormat.format(it)
                    }
                }
                launch {
                    _viewModel.endDateFlow.collectLatest {
                        val dateFormat = DateFormat.getDateFormat(requireContext())
                        binding.endDate.text = dateFormat.format(it)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun interestRateClick() {
        lifecycleScope.launch {
            val dialog = AmountDialogFragment.newInstance(
                BigDecimal.valueOf(_viewModel.interestRateFlow.first()),
                _mainViewModel.currency!!,
                false
            )
            dialog.setAmountDialogListener {
                _viewModel.setInterestRate(it.abs().toDouble())
            }
            dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
        }
    }

    private fun startDateClick() {
        lifecycleScope.launch {
            var millis = _viewModel.startDateFlow.first().time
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
                        _viewModel.setStartDate(calendar.time)
                    }
                }
                .show(parentFragmentManager, "DepositStartDate")
        }
    }

    private fun endDateClick() {
        lifecycleScope.launch {
            var millis = _viewModel.endDateFlow.first().time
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
                        _viewModel.setEndDate(calendar.time)
                    }
                }
                .show(parentFragmentManager, "DepositStartDate")
        }
    }

    private fun dateTouch(v: TextView, event: MotionEvent): Boolean {
        val drawableLeft = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }
}
