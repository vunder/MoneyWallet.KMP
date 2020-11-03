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
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDebitCardBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.math.BigDecimal
import javax.inject.Inject

class DebitCardEditFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: AccountEditViewModel? = null
    private var _binding: FragmentAccountEditDebitCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (activity != null) {
            (requireActivity().application as App).appComponent.inject(this)
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(AccountEditViewModel::class.java)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentAccountEditDebitCardBinding.inflate(inflater, container, false)
        RxView.clickEvents(binding.accountOverdraft).doOnNext { overdraftClick() }.subscribe()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel!!.additionalInfo().observe(viewLifecycleOwner, { info: String? ->
            val overdraft = AccountHelper.getValue(info, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
            binding.accountOverdraft.text = viewModel?.currency?.amountToText(overdraft)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun overdraftClick() {
        val overdraft = viewModel!!.getAdditionalValue(Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(overdraft, viewModel!!.currency!!, false)
        dialog.setAmountDialogListener { viewModel!!.setAdditionalValue(Account.OVERDRAFT_INFO, it.abs()) }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
