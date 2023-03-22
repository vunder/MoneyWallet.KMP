package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorOptionsBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow

@AndroidEntryPoint
class LoanCalculatorOptionsFragment : FragmentBase() {
    private val viewModel: LoanCalculatorViewModel by activityViewModels()
    private var _binding: FragmentLoanCalculatorOptionsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoanCalculatorOptionsBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.loanAmount.textChangesFlow()
                    .collectLatest { text ->
                        try {
                            viewModel.setLoadAmount(text.toDouble())
                        } catch (exception: NumberFormatException) {
                            //do nothing
                        }
                    }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.loanMonths.textChangesFlow()
                    .collectLatest { text ->
                        try {
                            viewModel.setMonths(text.toInt())
                        } catch (exception: NumberFormatException) {
                            //do nothing
                        }
                    }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.loanPercent.textChangesFlow()
                    .collectLatest { text ->
                        try {
                            viewModel.setYearlyPercent(text.toDouble())
                        } catch (exception: NumberFormatException) {
                            //do nothing
                        }
                    }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val currency = viewModel.mainCurrency.onEach {
                it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
            }
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(currency, viewModel.payment) { currency, payment ->
                    currency.amountToText(payment)
                }.collect {
                    binding.loanPayment.text = it
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val currency = viewModel.mainCurrency.onEach {
                it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
            }
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(currency, viewModel.price) { currency, payment ->
                    currency.amountToText(payment)
                }.collect {
                    binding.loanPrice.text = it
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
