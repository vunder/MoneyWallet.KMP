package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.MenuInflater
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext

internal class CreditCardAccountHolder(
    view: View,
    menuInflater: MenuInflater,
    contextMenuHandler: (() -> Unit)?
) : AccountHolder(view, menuInflater, contextMenuHandler) {
    private val availableTitleTextView = itemView.findViewById<TextView>(R.id.available_title)
    private val availableValueTextView = itemView.findViewById<TextView>(R.id.available_value)
    private val spendingProgressBar = itemView.findViewById<ProgressBar>(R.id.progress)

    override fun bind(
        account: Account,
        currency: Currency,
        reorder: Boolean,
        accountDao: AccountDao
    ) {
        super.bind(account, currency, reorder, accountDao)

        val creditLimit = AccountHelper.getValue(
            account.additionalInfo,
            Account.CREDIT_LIMIT_INFO,
            BigDecimal.ZERO
        )
        if (creditLimit.compareTo(BigDecimal.ZERO) != 0) {
            availableTitleTextView.visibility = View.VISIBLE
            availableValueTextView.visibility = View.VISIBLE
            spendingProgressBar.visibility = View.VISIBLE
            val available = (account.balance ?: BigDecimal.ZERO).subtract(creditLimit)
            availableValueTextView.text = currency.amountToText(available)
            spendingProgressBar.progress =
                available.divide(creditLimit, MathContext.DECIMAL128).abs()
                    .multiply(BigDecimal.valueOf(100)).toInt()
        } else {
            availableTitleTextView.visibility = View.GONE
            availableValueTextView.visibility = View.GONE
            spendingProgressBar.visibility = View.GONE
        }
    }
}
