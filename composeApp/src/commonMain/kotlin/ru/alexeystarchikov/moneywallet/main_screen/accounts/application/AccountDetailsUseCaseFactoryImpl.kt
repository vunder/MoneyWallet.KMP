package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.services.TimeService

class AccountDetailsUseCaseFactoryImpl(
    private val database: IMoneyWalletDatabase,
    private val timeService: TimeService,
    private val getAccountInterestInfoUseCase: GetAccountInterestInfoUseCase,
    private val calculateInterestUseCase: CalculateInterestUseCase,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor
) : AccountDetailsUseCaseFactory {
    override fun get(accountType: AccountType): AccountDetailsUseCase = when (accountType) {
        AccountType.BankAccount -> BankAccountDetailsUseCase(
            database,
            getAccountInterestInfoUseCase,
            calculateInterestUseCase,
            timeService,
            platform,
            transactionPreferences
        )

        AccountType.CreditCard -> CreditCardDetailsUseCase(
            database,
            timeService,
            platform,
            transactionPreferences
        )

        AccountType.DebitCard -> DebitCardDetailsUseCase(database, platform, transactionPreferences)
        AccountType.Deposit -> DepositDetailsUseCase(
            database,
            timeService,
            platform,
            transactionPreferences
        )

        else -> DefaultAccountDetailsUseCase(database, platform, transactionPreferences)
    }
}
