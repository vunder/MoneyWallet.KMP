package ru.alexeystarchikov.moneywallet.accounts.holders

import android.app.Activity
import android.view.View
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

internal class LoanAccountHolder(activity: Activity, view: View) : AccountHolder(activity, view) {
    private val mBalanceCaption = itemView.findViewById<TextView>(R.id.account_balance_caption)

    override fun bind(account: Account, currency: Currency, reorder: Boolean) {
        super.bind(account, currency, reorder)

//        if (account.balance == null) {
//            account.balance = mDatabase.accountDao.getBalance(account.id)
//        }
        mBalanceTextView.setText(currency.amountToText(account.balance!!.abs()))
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
