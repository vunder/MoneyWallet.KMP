package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class InterestRateSetupViewModel @Inject constructor(
    private val setAccountInterestInfoUseCase: SetAccountInterestInfoUseCase,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    fun setupInterestRatePayments(accountId: UUID, day: Int, hour: Int, minute: Int) {
        if (accountId.isEmpty())
            return

        if (setAccountInterestInfoUseCase(accountId, day, hour, minute)) {
            database.accountDao[accountId]?.let {
                database.accountDao.update(it)
            }
        }
    }
}