package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.View
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.math.BigDecimal

internal class DebitCardAccountHolder(
    view: View,
    private val clickHandler: (AccountWithCurrency) -> Unit,
    contextMenuHandler: ((AccountWithCurrency) -> Unit)?
) : AccountHolder(view, clickHandler, contextMenuHandler) {
    private val availableTitleTextView = itemView.findViewById<TextView>(R.id.available_title)
    private val availableValueTextView = itemView.findViewById<TextView>(R.id.available_value)

    override fun bind(
        account: AccountWithCurrency,
        reorder: Boolean,
        accountDao: AccountDao
    ) {
        super.bind(account, reorder, accountDao)

        var overdraft =
            AccountHelper.getValue(account.account.additionalInfo, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        if (overdraft.compareTo(BigDecimal.ZERO) != 0) {
            availableTitleTextView.visibility = View.VISIBLE
            availableValueTextView.visibility = View.VISIBLE
            overdraft = overdraft.add(account.account.balance ?: BigDecimal.ZERO)
            availableValueTextView.text = account.currency.amountToText(overdraft)
        } else {
            availableTitleTextView.visibility = View.GONE
            availableValueTextView.visibility = View.GONE
        }
    }
}
