package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.AccountType

fun AccountType?.getImageResource(): Int {
    return when (this) {
        AccountType.BankAccount -> R.drawable.account_type_bankaccount
        AccountType.Cash -> R.drawable.account_type_cash
        AccountType.Credit -> R.drawable.account_type_bankloan
        AccountType.CreditCard, AccountType.DebitCard -> R.drawable.account_type_card
        AccountType.Investments -> R.drawable.account_type_investments
        AccountType.Loan -> R.drawable.account_type_loan
        AccountType.Deposit -> R.drawable.account_type_bankaccount
        AccountType.Other -> R.drawable.account_type_other
        else -> android.R.color.transparent
    }
}
