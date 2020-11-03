package ru.alexeystarchikov.moneywallet.Accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBankAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class BankAccountEditFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: AccountEditViewModel? = null
    private var _binding: FragmentAccountEditBankAccountBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (activity != null) {
            (requireActivity().application as App).appComponent.inject(this)
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(AccountEditViewModel::class.java)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentAccountEditBankAccountBinding.inflate(inflater, container, false)
        RxView.clickEvents(binding.accountInterestRate).doOnNext { interestRateClick() }.subscribe()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel!!.additionalInfo().observe(viewLifecycleOwner, { info: String? ->
            val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
            binding.accountInterestRate.text = String.format(Locale.getDefault(), "%." + viewModel!!.currency!!.digits + "f%%", interestRate)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun interestRateClick() {
        val interestRate = viewModel!!.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
        val dialog = AmountDialogFragment.newInstance(BigDecimal.valueOf(interestRate), viewModel!!.currency!!, false)
        dialog.setAmountDialogListener { viewModel!!.setAdditionalValue(Account.INTEREST_RATE_INFO, it.abs().toDouble()) }
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }
}
