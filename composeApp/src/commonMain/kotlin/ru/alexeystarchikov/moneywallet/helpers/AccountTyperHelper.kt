package ru.alexeystarchikov.moneywallet.helpers

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_type_bankaccount
import moneywallet.composeapp.generated.resources.account_type_bankloan
import moneywallet.composeapp.generated.resources.account_type_card
import moneywallet.composeapp.generated.resources.account_type_cash
import moneywallet.composeapp.generated.resources.account_type_investments
import moneywallet.composeapp.generated.resources.account_type_loan
import moneywallet.composeapp.generated.resources.account_type_other
import moneywallet.composeapp.generated.resources.ic_icon
import org.jetbrains.compose.resources.DrawableResource
import ru.alexeystarchikov.moneywallet.models.AccountType

fun AccountType?.getImageResource(): DrawableResource {
    return when (this) {
        AccountType.BankAccount -> Res.drawable.account_type_bankaccount
        AccountType.Cash -> Res.drawable.account_type_cash
        AccountType.Credit -> Res.drawable.account_type_bankloan
        AccountType.CreditCard, AccountType.DebitCard -> Res.drawable.account_type_card
        AccountType.Investments -> Res.drawable.account_type_investments
        AccountType.Loan -> Res.drawable.account_type_loan
        AccountType.Deposit -> Res.drawable.account_type_bankaccount
        AccountType.Other -> Res.drawable.account_type_other

        else -> Res.drawable.ic_icon
    }
}
