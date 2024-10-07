package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.util.UUID

@HiltViewModel
class InterestRateSetupViewModel(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    fun setupInterestRatePayments(accountId: UUID, day: Int, hour: Int, minute: Int) {

    }
}