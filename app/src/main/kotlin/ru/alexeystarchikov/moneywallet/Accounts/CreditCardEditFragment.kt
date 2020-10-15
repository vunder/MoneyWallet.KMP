package ru.alexeystarchikov.moneywallet.Accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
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
import javax.inject.Inject

class CreditCardEditFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @BindView(R.id.account_credit_limit)
    lateinit var creditLimitButton: Button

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
        val view = inflater.inflate(R.layout.fragment_account_edit_credit_card, container, false)
        unbinder = ButterKnife.bind(this, view)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel!!.additionalInfo().observe(viewLifecycleOwner, { info: String? ->
            val creditLimit = AccountHelper.getValue(info, Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
            creditLimitButton.text = viewModel?.currency?.amountToText(creditLimit)
        })
    }

    override fun onDestroyView() {
        unbinder!!.unbind()
        super.onDestroyView()
    }

    @OnClick(R.id.account_credit_limit)
    fun creditLimitClick() {
        if (activity == null) return
        val creditLimit = viewModel!!.getAdditionalValue(Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
        val dialog = AmountDialogFragment.newInstance(creditLimit, viewModel!!.currency!!, creditLimit.compareTo(BigDecimal.ZERO) <= 0)
        dialog.setAmountDialogListener(object : AmountDialogFragment.AmountDialogListener {
            override fun onAmountInput(amount: BigDecimal) {
                viewModel!!.setAdditionalValue(Account.CREDIT_LIMIT_INFO, amount.abs().negate())
            }
        })
        dialog.show(requireActivity().supportFragmentManager, "OverdraftValueEditDialog")
    }
}
