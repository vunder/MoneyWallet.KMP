package ru.alexeystarchikov.moneywallet.Accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.OnClick
import butterknife.Unbinder
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class BankAccountEditFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @BindView(R.id.account_interest_rate)
    lateinit var interestRateButton: Button

    private var viewModel: AccountEditViewModel? = null
    private var unbinder: Unbinder? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (activity != null) {
            (requireActivity().application as App).appComponent.inject(this)
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(AccountEditViewModel::class.java)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_account_edit_bank_account, container, false)
        unbinder = ButterKnife.bind(this, view)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel!!.additionalInfo().observe(viewLifecycleOwner, { info: String? ->
            val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
            interestRateButton.text = String.format(Locale.getDefault(), "%." + viewModel!!.currency!!.digits + "f%%", interestRate)
        })
    }

    override fun onDestroyView() {
        unbinder?.unbind()
        super.onDestroyView()
    }

    @OnClick(R.id.account_interest_rate)
    fun interestRateClick() {
        if (activity == null) return
        val interestRate = viewModel!!.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
        val dialog = AmountDialogFragment.newInstance(BigDecimal.valueOf(interestRate), viewModel!!.currency!!, false)
        dialog.setAmountDialogListener(object : AmountDialogFragment.AmountDialogListener {
            override fun onAmountInput(amount: BigDecimal) {
                viewModel!!.setAdditionalValue(Account.INTEREST_RATE_INFO, amount.abs().toDouble())
            }
        })
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }
}
