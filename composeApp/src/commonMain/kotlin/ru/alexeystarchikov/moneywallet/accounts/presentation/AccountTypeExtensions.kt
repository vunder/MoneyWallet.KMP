package ru.alexeystarchikov.moneywallet.accounts.presentation

import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_type_bankaccount
import moneywallet.composeapp.generated.resources.account_type_cash
import moneywallet.composeapp.generated.resources.account_type_credit
import moneywallet.composeapp.generated.resources.account_type_creditcard
import moneywallet.composeapp.generated.resources.account_type_debitcard
import moneywallet.composeapp.generated.resources.account_type_deposit
import moneywallet.composeapp.generated.resources.account_type_investments
import moneywallet.composeapp.generated.resources.account_type_loan
import moneywallet.composeapp.generated.resources.account_type_other
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.AccountType

@Composable
fun getAccountTypeText(type: AccountType): String =
    stringResource(
        when (type) {
            AccountType.BankAccount -> Res.string.account_type_bankaccount
            AccountType.Cash -> Res.string.account_type_cash
            AccountType.Credit -> Res.string.account_type_credit
            AccountType.CreditCard -> Res.string.account_type_creditcard
            AccountType.DebitCard -> Res.string.account_type_debitcard
            AccountType.Investments -> Res.string.account_type_investments
            AccountType.Loan -> Res.string.account_type_loan
            AccountType.Deposit -> Res.string.account_type_deposit
            AccountType.Other -> Res.string.account_type_other
        }
    )
