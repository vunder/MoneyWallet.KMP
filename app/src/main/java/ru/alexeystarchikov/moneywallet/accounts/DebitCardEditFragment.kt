package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDebitCardBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.math.BigDecimal
import javax.inject.Inject

@AndroidEntryPoint
class DebitCardEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: AccountEditViewModel? = null
    private var _binding: FragmentAccountEditDebitCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel =
            ViewModelProvider(requireActivity(), viewModelFactory)[AccountEditViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditDebitCardBinding.inflate(inflater, container, false)
        binding.accountOverdraft.setOnClickListener { overdraftClick() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel!!.additionalInfo().observe(viewLifecycleOwner) { info: String? ->
            val overdraft = AccountHelper.getValue(info, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
            binding.accountOverdraft.text = viewModel?.currency?.amountToText(overdraft)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun overdraftClick() {
        val overdraft = viewModel!!.getAdditionalValue(Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(overdraft, viewModel!!.currency!!, false)
        dialog.setAmountDialogListener {
            viewModel!!.setAdditionalValue(
                Account.OVERDRAFT_INFO,
                it.abs()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
