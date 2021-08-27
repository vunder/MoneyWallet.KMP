package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.MenuInflater
import android.view.View
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

internal class LoanAccountHolder(
    view: View,
    menuInflater: MenuInflater,
    contextMenuHandler: (() -> Unit)?
) : AccountHolder(view, menuInflater, contextMenuHandler) {
    private val mBalanceCaption = itemView.findViewById<TextView>(R.id.account_balance_caption)

    override fun bind(
        account: Account,
        currency: Currency,
        reorder: Boolean,
        accountDao: AccountDao
    ) {
        super.bind(account, currency, reorder, accountDao)

        mBalanceTextView.text = currency.amountToText(account.balance?.abs() ?: BigDecimal.ZERO)
        when {
            account.balance!! > BigDecimal.ZERO -> {
                mBalanceCaption.setText(R.string.account_loan_owes_you)
            }
            account.balance!! < BigDecimal.ZERO -> {
                mBalanceCaption.setText(R.string.account_loan_you_owe)
            }
            else -> {
                mBalanceCaption.setText(R.string.dialog_ok)
                mBalanceTextView.text = " "
            }
        }
    }
}
