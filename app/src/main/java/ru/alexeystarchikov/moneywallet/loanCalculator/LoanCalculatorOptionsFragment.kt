package ru.alexeystarchikov.moneywallet.loanCalculator

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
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
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorOptionsBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale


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

        binding.loanAmount.addTextChangedListener(textChangedListener)

        if (viewModel.getAmount() > 1e-6)
            binding.loanAmount.setText(viewModel.getAmount().toString())
        if (viewModel.getMonths() > 0)
            binding.loanMonths.setText(viewModel.getMonths().toString())
        if (viewModel.getPercent() > 0)
            binding.loanPercent.setText(viewModel.getPercent().toString())

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                launch {
                    binding.loanAmount.textChangesFlow()
                        .filter { it.isNotEmpty() }
                        .collectLatest { text ->
                            try {
                                viewModel.setLoadAmount(text.trimValue().toDouble())
                            } catch (exception: NumberFormatException) {
                                exception.printStackTrace()
                            }
                        }
                }

                launch {
                    binding.loanMonths.textChangesFlow()
                        .filter { it.isNotEmpty() }
                        .collectLatest { text ->
                            try {
                                viewModel.setMonths(text.toInt())
                            } catch (exception: NumberFormatException) {
                                exception.printStackTrace()
                            }
                        }
                }

                launch {
                    binding.loanPercent.textChangesFlow()
                        .filter { it.isNotEmpty() }
                        .collectLatest { text ->
                            try {
                                viewModel.setYearlyPercent(text.toDouble())
                            } catch (exception: NumberFormatException) {
                                exception.printStackTrace()
                            }
                        }
                }

                val currency = viewModel.mainCurrency.onEach {
                    it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
                }
                launch {
                    combine(currency, viewModel.payment) { currency, payment ->
                        currency.amountToText(payment)
                    }.collect {
                        binding.loanPayment.text = it
                    }
                }

                launch {
                    combine(currency, viewModel.price) { currency, payment ->
                        currency.amountToText(payment)
                    }.collect {
                        binding.loanPrice.text = it
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private val textChangedListener = object : TextWatcher {
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
        }

        override fun afterTextChanged(s: Editable?) {
            binding.loanAmount.removeTextChangedListener(this)

            try {
                val originalString = s.toString().trimValue()
                val value = originalString.toDouble()
                val formattedString = formatter.format(value)

                //setting text after format to EditText
                binding.loanAmount.setText(formattedString)
                binding.loanAmount.setSelection(binding.loanAmount.text?.length ?: 0)
            } catch (nfe: java.lang.NumberFormatException) {
                nfe.printStackTrace()
            }

            binding.loanAmount.addTextChangedListener(this)
        }

        init {
            formatter.applyPattern("#,###.##")
        }
    }

    private fun String.trimValue() = this
        .replace(",".toRegex(), "")
        .replace(" ".toRegex(), "")
        .replace(" ".toRegex(), "")

}
