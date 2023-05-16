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
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBankAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
import java.util.*

@AndroidEntryPoint
class BankAccountEditFragment : FragmentBase() {
    private val mViewModel: AccountEditViewModel by activityViewModels()
    private var _binding: FragmentAccountEditBankAccountBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditBankAccountBinding.inflate(inflater, container, false)
        binding.accountInterestRate.setOnClickListener { interestRateClick() }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.additionalInfo().collect { info: String? ->
                    val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
                    binding.accountInterestRate.text = String.format(
                        Locale.getDefault(),
                        "%.${mViewModel.currency!!.digits}f%%",
                        interestRate
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun interestRateClick() {
        val interestRate = mViewModel.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
        val dialog = AmountDialogFragment.newInstance(
            BigDecimal.valueOf(interestRate),
            mViewModel.currency!!,
            false
        )
        dialog.setAmountDialogListener {
            mViewModel.setAdditionalValue(
                Account.INTEREST_RATE_INFO,
                it.abs().toDouble()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }
}
