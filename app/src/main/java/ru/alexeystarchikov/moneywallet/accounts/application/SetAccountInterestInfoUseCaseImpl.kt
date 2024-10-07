package ru.alexeystarchikov.moneywallet.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.util.UUID
import javax.inject.Inject

class SetAccountInterestInfoUseCaseImpl @Inject constructor(
    private val database: MoneyWalletDatabase
): SetAccountInterestInfoUseCase {
    override fun invoke(accountId: UUID, day: Int, hour: Int, minute: Int) {
        TODO("Not yet implemented")
    }
}