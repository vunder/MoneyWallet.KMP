package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorOptionsBinding
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import javax.inject.Inject

class LoanCalculatorOptionsFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: LoanCalculatorViewModel? = null
    private var _binding: FragmentLoanCalculatorOptionsBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        ).get(LoanCalculatorViewModel::class.java)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoanCalculatorOptionsBinding.inflate(inflater, container, false)

        lifecycleScope.launchWhenStarted {
            binding.loanAmount.textChangesFlow(this)
                .collectLatest { text ->
                    try {
                        viewModel?.setLoadAmount(text.toDouble())
                    } catch (exception: NumberFormatException) {
                        //do nothing
                    }
                }
        }
        lifecycleScope.launchWhenStarted {
            binding.loanMonths.textChangesFlow(this)
                .collectLatest { text ->
                    try {
                        viewModel?.setMonths(text.toInt())
                    } catch (exception: NumberFormatException) {
                        //do nothing
                    }
                }
        }
        lifecycleScope.launchWhenStarted {
            binding.loanPercent.textChangesFlow(this)
                .collectLatest { text ->
                    try {
                        viewModel?.setYearlyPercent(text.toDouble())
                    } catch (exception: NumberFormatException) {
                        //do nothing
                    }
                }
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel?.payment()?.observe(viewLifecycleOwner, {
            binding.loanPayment.text = it
        })
        viewModel?.price()?.observe(viewLifecycleOwner, {
            binding.loanPrice.text = it
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
