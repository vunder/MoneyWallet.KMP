package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collectLatest
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.CreditCardExtrasEditViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditCreditCardBinding
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.math.BigDecimal
import javax.inject.Inject

class CreditCardEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var _viewModel: CreditCardExtrasEditViewModel
    private lateinit var _mainViewModel: AccountEditViewModel
    private var _binding: FragmentAccountEditCreditCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        _viewModel =
            ViewModelProvider(this, viewModelFactory)[CreditCardExtrasEditViewModel::class.java]
        _mainViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory)[AccountEditViewModel::class.java]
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

        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _mainViewModel.additionalInfoFlow().collectLatest {
                    _viewModel.setAdditionalInfo(it)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.info.collectLatest {
                    _mainViewModel.setAdditionalInfo(it)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.creditLimitValue.collectLatest {
                    binding.accountCreditLimit.text = _mainViewModel.currency?.amountToText(it)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.gracePeriodValue.collectLatest {
                    if (it.toString() != binding.gracePeriod.text.toString())
                        binding.gracePeriod.setText(it.toString())
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                _viewModel.gracePeriodDayValue.collectLatest {
                    if (it.toString() != binding.gracePeriodDay.text.toString())
                        binding.gracePeriodDay.setText(it.toString())
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.gracePeriod.collectLatestChange { _viewModel.setGracePeriodText(it) }
                _viewModel.gracePeriodError.collect {
                    binding.gracePeriod.error = when (it) {
                        CreditCardExtrasEditViewModel.GracePeriodErrorType.NoError ->
                            null
                        CreditCardExtrasEditViewModel.GracePeriodErrorType.WrongNumber ->
                            getString(R.string.account_credit_card_wrong_numeric_value)
                        CreditCardExtrasEditViewModel.GracePeriodErrorType.WrongPeriodValue ->
                            getString(R.string.account_credit_card_grace_period_wrong_value)
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.gracePeriodDay.collectLatestChange { _viewModel.setGracePeriodDayText(it) }
                _viewModel.gracePeriodDayError.collect {
                    binding.gracePeriodDay.error = when (it) {
                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.NoError ->
                            null
                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.WrongNumber ->
                            getString(R.string.account_credit_card_wrong_numeric_value)
                        CreditCardExtrasEditViewModel.GracePeriodDayErrorType.WrongDayValue ->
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
        val dialog = AmountDialogFragment.newInstance(
            _viewModel.creditLimit,
            _mainViewModel.currency!!,
            _viewModel.creditLimit <= BigDecimal.ZERO
        )
        dialog.setAmountDialogListener {
            _viewModel.creditLimit = it.abs().negate()
        }
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
