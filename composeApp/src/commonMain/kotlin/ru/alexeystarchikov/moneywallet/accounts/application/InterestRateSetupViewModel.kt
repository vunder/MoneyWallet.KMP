package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import kotlin.uuid.Uuid

class InterestRateSetupViewModel(
    private val setAccountInterestInfoUseCase: SetAccountInterestInfoUseCase,
    private val database: IMoneyWalletDatabase
) : ViewModel() {
    fun setupInterestRatePayments(
        accountId: Uuid,
        day: Int,
        hour: Int,
        minute: Int,
        onDone: () -> Unit
    ) =
        viewModelScope.launch(Dispatchers.IO) {
            if (accountId.isEmpty())
                return@launch

            if (setAccountInterestInfoUseCase(accountId, day, hour, minute)) {
                database.accountDao.get(accountId)?.let {
                    database.accountDao.update(it)
                }
            }

            onDone()
        }
}