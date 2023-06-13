package ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*
import javax.inject.Inject

class DepositExtrasEditViewModel @Inject constructor() : AccountExtraEditViewModel() {
    private val _interestRateFlow = MutableSharedFlow<Double>(1)
    private val _startDateFlow = MutableSharedFlow<Date>(1)
    private val _endDateFlow = MutableSharedFlow<Date>(1)

    val interestRateFlow = _interestRateFlow.asSharedFlow()
    val startDateFlow = _startDateFlow.asSharedFlow()
    val endDateFlow = _endDateFlow.asSharedFlow()

    override fun refresh(info: String?) {
        val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
        viewModelScope.launch {
            _interestRateFlow.emit(interestRate)
        }

        val savingStartDate =
            AccountHelper.getValue(info, Account.SAVING_ACCOUNT_START_DATE, Date())
        viewModelScope.launch {
            _startDateFlow.emit(savingStartDate)
        }

        val savingEndDate = AccountHelper.getValue(info, Account.SAVING_ACCOUNT_END_DATE, Date())
        viewModelScope.launch {
            _endDateFlow.emit(savingEndDate)
        }
    }

    fun setInterestRate(value: Double) = this.setAdditionalValue(Account.INTEREST_RATE_INFO, value)

    fun setStartDate(value: Date) =
        this.setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, value)

    fun setEndDate(value: Date) = this.setAdditionalValue(Account.SAVING_ACCOUNT_END_DATE, value)
}
