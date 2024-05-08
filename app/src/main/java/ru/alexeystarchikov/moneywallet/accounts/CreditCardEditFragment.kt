package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.View
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.CreditCardExtrasEditViewModel
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel

@AndroidEntryPoint
class CreditCardEditFragment : FragmentBase() {
    private val _viewModel: CreditCardExtrasEditViewModel by viewModels()
    private val _mainViewModel: AccountEditViewModel by activityViewModels()

//    override fun onCreateView(
//        inflater: LayoutInflater,
//        container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentAccountEditCreditCardBinding.inflate(inflater, container, false)
//        binding.accountCreditLimit.setOnClickListener { creditLimitClick() }
//        return binding.root
//    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _mainViewModel.additionalInfo().collectLatest {
//                    _viewModel.setAdditionalInfo(it)
//                }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.info.collectLatest {
//                    _mainViewModel.setAdditionalInfo(it)
//                }
//            }
//        }

//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.creditLimitValue.collectLatest {
//                    binding.accountCreditLimit.text = _mainViewModel.currency?.amountToText(it)
//                }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.gracePeriodValue.collectLatest {
//                    if (it.toString() != binding.gracePeriod.text.toString())
//                        binding.gracePeriod.setText(it.toString())
//                }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.gracePeriodDayValue.collectLatest {
//                    if (it.toString() != binding.gracePeriodDay.text.toString())
//                        binding.gracePeriodDay.setText(it.toString())
//                }
//            }
//        }
//
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                binding.gracePeriod.collectLatestChange { _viewModel.setGracePeriodText(it) }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.gracePeriodError.collect {
//                    binding.gracePeriodLayout.error = when (it) {
//                        CreditCardExtrasEditViewModel.GracePeriodErrorType.NoError ->
//                            null
//
//                        CreditCardExtrasEditViewModel.GracePeriodErrorType.WrongNumber ->
//                            getString(R.string.account_credit_card_wrong_numeric_value)
//
//                        CreditCardExtrasEditViewModel.GracePeriodErrorType.WrongPeriodValue ->
//                            getString(R.string.account_credit_card_grace_period_wrong_value)
//                    }
//                }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                binding.gracePeriodDay.collectLatestChange { _viewModel.setGracePeriodDayText(it) }
//            }
//        }
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                _viewModel.gracePeriodDayError.collect {
//                    binding.gracePeriodDayLayout.error = when (it) {
//                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.NoError ->
//                            null
//
//                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.WrongNumber ->
//                            getString(R.string.account_credit_card_wrong_numeric_value)
//
//                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.WrongDayValue ->
//                            getString(R.string.account_credit_card_grace_period_day_wrong_value)
//                    }
//                }
//            }
//        }
    }

    private fun creditLimitClick() {
//        lifecycleScope.launch {
//            AmountDialogFragment.compute(
//                requireActivity().supportFragmentManager,
//                _viewModel.creditLimit,
//                _mainViewModel.currency!!,
//                _viewModel.creditLimit <= BigDecimal.ZERO
//            ).collect { _viewModel.creditLimit = it.abs().negate() }
//        }
    }
}
