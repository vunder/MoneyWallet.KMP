package ru.alexeystarchikov.moneywallet.accounts

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.DatePicker
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collectLatest
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.DepositExtrasEditViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDepositBinding
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class DepositEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var timeService: TimeService

    private lateinit var _viewModel: DepositExtrasEditViewModel
    private lateinit var _mainViewModel: AccountEditViewModel
    private var _binding: FragmentAccountEditDepositBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        _viewModel = ViewModelProvider(
            this,
            viewModelFactory
        )[DepositExtrasEditViewModel::class.java]
        _mainViewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[AccountEditViewModel::class.java]
    }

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
        val calendar = timeService.getCurrent()
        calendar.time = _viewModel.startDate
        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                val calendar2 = timeService.getCurrent()
                calendar2.time = _viewModel.startDate
                calendar2[Calendar.YEAR] = year
                calendar2[Calendar.MONTH] = month
                calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                _viewModel.startDate = calendar2.time
            },
            calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
        )
        datePickerDialog.show()
    }

    private fun endDateClick() {
        val calendar = timeService.getCurrent()
        calendar.time = _viewModel.endDate
        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                val calendar2 = timeService.getCurrent()
                calendar2.time = _viewModel.endDate
                calendar2[Calendar.YEAR] = year
                calendar2[Calendar.MONTH] = month
                calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                _viewModel.endDate = calendar2.time
            },
            calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
        )
        datePickerDialog.show()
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
