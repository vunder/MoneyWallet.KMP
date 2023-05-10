package ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*
import javax.inject.Inject

class DepositExtrasEditViewModel @Inject constructor() : AccountExtraEditViewModel() {
    private var _interestRate = 0.0
    private var _startDate = Date()
    private var _endDate = Date()
    private val _interestRateFlow = MutableStateFlow(_interestRate)
    private val _startDateFlow = MutableStateFlow(_startDate)
    private val _endDateFlow = MutableStateFlow(_endDate)

    val interestRateValue = _interestRateFlow.asStateFlow()
    val startDateValue = _startDateFlow.asStateFlow()
    val endDateValue = _endDateFlow.asStateFlow()

    override fun refresh(info: String?) {
        val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
        _interestRateFlow.update { interestRate }

        val savingStartDate =
            AccountHelper.getValue(info, Account.SAVING_ACCOUNT_START_DATE, Date())
        _startDateFlow.update { savingStartDate }

        val savingEndDate =
            AccountHelper.getValue(info, Account.SAVING_ACCOUNT_END_DATE, Date())
        _endDateFlow.update { savingEndDate }
    }

    var interestRate: Double
        get() = _interestRate
        set(value) {
            this.setAdditionalValue(Account.INTEREST_RATE_INFO, value)
        }

    var startDate: Date
        get() = _startDate
        set(date) {
            this.setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, date)
        }

    var endDate: Date
        get() = _endDate
        set(date) {
            this.setAdditionalValue(Account.SAVING_ACCOUNT_END_DATE, date)
        }
}
