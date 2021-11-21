package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.View
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import java.math.BigDecimal

internal class LoanAccountHolder(
    view: View,
    private val clickHandler: (AccountWithCurrency) -> Unit,
    contextMenuHandler: ((AccountWithCurrency) -> Unit)?
) : AccountHolder(view, clickHandler, contextMenuHandler) {
    private val mBalanceCaption = itemView.findViewById<TextView>(R.id.account_balance_caption)

    override fun bind(
        account: AccountWithCurrency,
        reorder: Boolean,
        accountDao: AccountDao
    ) {
        super.bind(account, reorder, accountDao)

        mBalanceTextView.text = account.currency.amountToText(account.account.balance?.abs() ?: BigDecimal.ZERO)
        when {
            account.account.balance!! > BigDecimal.ZERO -> {
                mBalanceCaption.setText(R.string.account_loan_owes_you)
            }
            account.account.balance!! < BigDecimal.ZERO -> {
                mBalanceCaption.setText(R.string.account_loan_you_owe)
            }
            else -> {
                mBalanceCaption.setText(R.string.dialog_ok)
                mBalanceTextView.text = " "
            }
        }
    }
}
