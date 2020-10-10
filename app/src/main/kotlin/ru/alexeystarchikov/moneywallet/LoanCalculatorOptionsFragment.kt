package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import io.reactivex.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorOptionsBinding
import java.math.BigDecimal
import javax.inject.Inject

class LoanCalculatorOptionsFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: LoanCalculatorViewModel? = null
    private var binding: FragmentLoanCalculatorOptionsBinding? = null
    private val compositeDisposable = CompositeDisposable()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(LoanCalculatorViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentLoanCalculatorOptionsBinding.inflate(inflater, container, false)
        compositeDisposable.add(RxTextView.textChanges(binding?.loanAmount).subscribe { text: String ->
            try {
                viewModel!!.setLoadAmount(text.toDouble())
            } catch (exception: NumberFormatException) {
                //do nothing
            }
        })
        compositeDisposable.add(RxTextView.textChanges(binding?.loanMonths).subscribe { text: String ->
            try {
                viewModel!!.setMonths(text.toInt())
            } catch (exception: NumberFormatException) {
                //do nothing
            }
        })
        compositeDisposable.add(RxTextView.textChanges(binding?.loanPercent).subscribe { text: String ->
            try {
                viewModel!!.setYearlyPercent(text.toDouble())
            } catch (exception: NumberFormatException) {
                //do nothing
            }
        })
        return binding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel?.payment()?.observe(viewLifecycleOwner, {
            binding?.loanPayment?.text = viewModel?.mainCurrency?.amountToText(BigDecimal.valueOf(it ?: 0.0))
        })
        viewModel?.price()?.observe(viewLifecycleOwner, {
            binding?.loanPrice?.text = viewModel?.mainCurrency?.amountToText(BigDecimal.valueOf(it ?: 0.0))
        })
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        compositeDisposable.dispose()
        super.onDestroy()
    }
}
