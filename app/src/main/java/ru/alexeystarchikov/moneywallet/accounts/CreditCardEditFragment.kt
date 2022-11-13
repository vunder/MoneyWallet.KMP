package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditCreditCardBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.viewModels.CreditCardAccountEditViewModel
import java.math.BigDecimal
import javax.inject.Inject

class CreditCardEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: CreditCardAccountEditViewModel? = null
    private var _binding: FragmentAccountEditCreditCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        viewModel =
            ViewModelProvider(
                requireActivity(),
                viewModelFactory
            )[CreditCardAccountEditViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditCreditCardBinding.inflate(inflater, container, false)
        binding.accountCreditLimit.setOnClickListener { creditLimitClick() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel!!.additionalInfo().observe(viewLifecycleOwner) { info: String? ->
            val creditLimit =
                AccountHelper.getValue(info, Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
            binding.accountCreditLimit.text = viewModel?.currency?.amountToText(creditLimit)
            val gracePeriod =
                AccountHelper.getValue(info, Account.GRACE_PERIOD, 0)
            if (gracePeriod.toString() != binding.gracePeriod.text.toString())
                binding.gracePeriod.setText(gracePeriod.toString())
            val gracePeriodDay =
                AccountHelper.getValue(info, Account.GRACE_PERIOD_DAY, 1)
            if (gracePeriodDay.toString() != binding.gracePeriodDay.text.toString())
                binding.gracePeriodDay.setText(gracePeriodDay.toString())
        }

        lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.gracePeriod.collectLatestChange { viewModel?.setGracePeriodText(it) }
                viewModel?.gracePeriodError?.collect {
                    binding.gracePeriod.error = when (it) {
                        CreditCardAccountEditViewModel.GracePeriodErrorType.NoError ->
                            null
                        CreditCardAccountEditViewModel.GracePeriodErrorType.WrongNumber ->
                            getString(R.string.account_credit_card_wrong_numeric_value)
                        CreditCardAccountEditViewModel.GracePeriodErrorType.WrongPeriodValue ->
                            getString(R.string.account_credit_card_grace_period_wrong_value)
                    }
                }
            }
        }
        lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.gracePeriodDay.collectLatestChange { viewModel?.setGracePeriodDayText(it) }
                viewModel?.gracePeriodDayError?.collect {
                    binding.gracePeriodDay.error = when (it) {
                        CreditCardAccountEditViewModel.GracePeriodDayErrorType.NoError ->
                            null
                        CreditCardAccountEditViewModel.GracePeriodDayErrorType.WrongNumber ->
                            getString(R.string.account_credit_card_wrong_numeric_value)
                        CreditCardAccountEditViewModel.GracePeriodDayErrorType.WrongDayValue ->
                            getString(R.string.account_credit_card_grace_period_day_wrong_value)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun creditLimitClick() {
        val creditLimit = viewModel!!.getAdditionalValue(Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(
            creditLimit,
            viewModel!!.currency!!,
            creditLimit <= BigDecimal.ZERO
        )
        dialog.setAmountDialogListener {
            viewModel!!.setAdditionalValue(
                Account.CREDIT_LIMIT_INFO,
                it.abs().negate()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
