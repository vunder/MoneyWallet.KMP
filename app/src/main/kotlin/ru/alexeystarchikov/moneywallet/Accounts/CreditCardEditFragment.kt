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
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditCreditCardBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.math.BigDecimal
import javax.inject.Inject

class CreditCardEditFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: AccountEditViewModel? = null
    private var _binding: FragmentAccountEditCreditCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(AccountEditViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentAccountEditCreditCardBinding.inflate(inflater, container, false)
        RxView.clickEvents(binding.accountCreditLimit).doOnNext { creditLimitClick() }.subscribe()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel!!.additionalInfo().observe(viewLifecycleOwner, { info: String? ->
            val creditLimit = AccountHelper.getValue(info, Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
            binding.accountCreditLimit.text = viewModel?.currency?.amountToText(creditLimit)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun creditLimitClick() {
        if (activity == null) return
        val creditLimit = viewModel!!.getAdditionalValue(Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(creditLimit, viewModel!!.currency!!, creditLimit.compareTo(BigDecimal.ZERO) <= 0)
        dialog.setAmountDialogListener { viewModel!!.setAdditionalValue(Account.CREDIT_LIMIT_INFO, it.abs().negate()) }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
