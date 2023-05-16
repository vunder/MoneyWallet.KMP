package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditDebitCardBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.math.BigDecimal

@AndroidEntryPoint
class DebitCardEditFragment : FragmentBase() {
    private val viewModel: AccountEditViewModel by activityViewModels()
    private var _binding: FragmentAccountEditDebitCardBinding? = null
    private val binding get() = _binding!!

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

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.additionalInfo().collect { info ->
                    val overdraft =
                        AccountHelper.getValue(info, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
                    binding.accountOverdraft.text = viewModel.currency?.amountToText(overdraft)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun overdraftClick() {
        val overdraft = viewModel.getAdditionalValue(Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(overdraft, viewModel.currency!!, false)
        dialog.setAmountDialogListener {
            viewModel.setAdditionalValue(
                Account.OVERDRAFT_INFO,
                it.abs()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
