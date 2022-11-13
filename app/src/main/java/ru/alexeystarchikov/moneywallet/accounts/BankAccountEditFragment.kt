package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBankAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class BankAccountEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var timeService: TimeService

    lateinit var viewModel: AccountEditViewModel
    private var _binding: FragmentAccountEditBankAccountBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[AccountEditViewModel::class.java]
    }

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

        viewModel.additionalInfo().observe(viewLifecycleOwner) { info: String? ->
            val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
            binding.accountInterestRate.text = String.format(
                Locale.getDefault(),
                "%.${viewModel.currency!!.digits}f%%",
                interestRate
            )
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun interestRateClick() {
        val interestRate = viewModel.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
        val dialog = AmountDialogFragment.newInstance(
            BigDecimal.valueOf(interestRate),
            viewModel.currency!!,
            false
        )
        dialog.setAmountDialogListener {
            viewModel.setAdditionalValue(
                Account.INTEREST_RATE_INFO,
                it.abs().toDouble()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }
}
