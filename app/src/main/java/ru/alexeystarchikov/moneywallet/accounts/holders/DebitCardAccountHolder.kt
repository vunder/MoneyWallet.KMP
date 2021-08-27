package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.MenuInflater
import android.view.View
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

internal class DebitCardAccountHolder(
    view: View,
    menuInflater: MenuInflater,
    contextMenuHandler: (() -> Unit)?
) : AccountHolder(view, menuInflater, contextMenuHandler) {
    private val availableTitleTextView = itemView.findViewById<TextView>(R.id.available_title)
    private val availableValueTextView = itemView.findViewById<TextView>(R.id.available_value)

    override fun bind(
        account: Account,
        currency: Currency,
        reorder: Boolean,
        accountDao: AccountDao
    ) {
        super.bind(account, currency, reorder, accountDao)

        var overdraft =
            AccountHelper.getValue(account.additionalInfo, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        if (overdraft.compareTo(BigDecimal.ZERO) != 0) {
            availableTitleTextView.visibility = View.VISIBLE
            availableValueTextView.visibility = View.VISIBLE
            overdraft = overdraft.add(account.balance ?: BigDecimal.ZERO)
            availableValueTextView.text = currency.amountToText(overdraft)
        } else {
            availableTitleTextView.visibility = View.GONE
            availableValueTextView.visibility = View.GONE
        }
    }
}
