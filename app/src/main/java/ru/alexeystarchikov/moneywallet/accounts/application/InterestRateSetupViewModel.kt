package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class InterestRateSetupViewModel @Inject constructor(
    private val setAccountInterestInfoUseCase: SetAccountInterestInfoUseCase
) : ViewModel() {
    fun setupInterestRatePayments(accountId: UUID, day: Int, hour: Int, minute: Int) {
        setAccountInterestInfoUseCase(accountId, day, hour, minute)
    }
}