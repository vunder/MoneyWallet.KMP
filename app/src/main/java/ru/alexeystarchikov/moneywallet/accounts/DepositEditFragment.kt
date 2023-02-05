package ru.alexeystarchikov.moneywallet.accounts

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
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.DepositExtrasEditViewModel
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDepositBinding
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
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

        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _mainViewModel.additionalInfoFlow().collectLatest(_viewModel::setAdditionalInfo)
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.info.collectLatest(_mainViewModel::setAdditionalInfo)
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.interestRateValue.collectLatest {
                    binding.accountInterestRate.text = String.format(
                        Locale.getDefault(),
                        "%.${_mainViewModel.currency!!.digits}f%%",
                        it
                    )
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.startDateValue.collectLatest {
                    val dateFormat = DateFormat.getDateFormat(requireContext())
                    binding.startDate.text = dateFormat.format(it)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.endDateValue.collectLatest {
                    val dateFormat = DateFormat.getDateFormat(requireContext())
                    binding.endDate.text = dateFormat.format(it)
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun interestRateClick() {
        val dialog = AmountDialogFragment.newInstance(
            BigDecimal.valueOf(_viewModel.interestRate),
            _mainViewModel.currency!!,
            false
        )
        dialog.setAmountDialogListener {
            _viewModel.interestRate = it.abs().toDouble()
        }
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }

    private fun startDateClick() {
        MaterialDatePicker.Builder.datePicker()
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setSelection(_viewModel.startDate.time)
            .build()
            .apply {
                addOnPositiveButtonClickListener { dateInMillis ->
                    val calendar = Calendar.getInstance(Locale.getDefault())
                    calendar.timeInMillis = dateInMillis
                    calendar.resetTime()
                    _viewModel.startDate = calendar.time
                }
            }
            .show(parentFragmentManager, "DepositStartDate")
    }

    private fun endDateClick() {
        MaterialDatePicker.Builder.datePicker()
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setSelection(_viewModel.endDate.time)
            .build()
            .apply {
                addOnPositiveButtonClickListener { dateInMillis ->
                    val calendar = Calendar.getInstance(Locale.getDefault())
                    calendar.timeInMillis = dateInMillis
                    calendar.resetTime()
                    _viewModel.endDate = calendar.time
                }
            }
            .show(parentFragmentManager, "DepositStartDate")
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
