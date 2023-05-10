package ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import java.math.BigDecimal
import javax.inject.Inject

class CreditCardExtrasEditViewModel @Inject constructor() : AccountExtraEditViewModel() {
    enum class GracePeriodErrorType {
        NoError,
        WrongNumber,
        WrongPeriodValue
    }

    enum class GracePeriodDayErrorType {
        NoError,
        WrongNumber,
        WrongDayValue
    }

    private var _creditLimit = BigDecimal.ZERO
    private var _gracePeriod = 0
    private var _gracePeriodDay = 1
    private val _creditLimitFlow = MutableStateFlow(_creditLimit)
    private val _gracePeriodFlow = MutableStateFlow(_gracePeriod)
    private val _gracePeriodDayFlow = MutableStateFlow(_gracePeriodDay)
    private val mGracePeriodErrorFlow = MutableStateFlow(GracePeriodErrorType.NoError)
    private val mGracePeriodDayErrorFlow = MutableStateFlow(GracePeriodDayErrorType.NoError)

    val creditLimitValue = _creditLimitFlow.asStateFlow()
    val gracePeriodValue = _gracePeriodFlow.asStateFlow()
    val gracePeriodDayValue = _gracePeriodDayFlow.asStateFlow()
    val gracePeriodError = mGracePeriodErrorFlow.asStateFlow()
    val gracePeriodDayError = mGracePeriodDayErrorFlow.asStateFlow()

    override fun refresh(info: String?) {
        val creditLimit =
            AccountHelper.getValue(info, Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)
        _creditLimitFlow.update { creditLimit }

        val gracePeriod =
            AccountHelper.getValue(info, Account.GRACE_PERIOD, 0)
        _gracePeriodFlow.update { gracePeriod }

        val gracePeriodDay =
            AccountHelper.getValue(info, Account.GRACE_PERIOD_DAY, 1)
        _gracePeriodDayFlow.update { gracePeriodDay }
    }

    fun setGracePeriodText(text: String) {
        text.toIntOrNull()?.let { value ->
            if (value < 0)
                mGracePeriodErrorFlow.update { GracePeriodErrorType.WrongPeriodValue }
            else
                mGracePeriodErrorFlow.update { GracePeriodErrorType.NoError }
            setAdditionalValue(Account.GRACE_PERIOD, value)
        } ?: run {
            mGracePeriodErrorFlow.update { GracePeriodErrorType.WrongNumber }
        }
    }

    fun setGracePeriodDayText(text: String) {
        text.toIntOrNull()?.let { value ->
            if (value < 1 || value > 31)
                mGracePeriodDayErrorFlow.update { GracePeriodDayErrorType.WrongDayValue }
            else
                mGracePeriodDayErrorFlow.update { GracePeriodDayErrorType.NoError }
            setAdditionalValue(Account.GRACE_PERIOD_DAY, value)
        } ?: run {
            mGracePeriodDayErrorFlow.update { GracePeriodDayErrorType.WrongNumber }
        }
    }

    var creditLimit: BigDecimal
        get() = _creditLimit
        set(value) {
            this.setAdditionalValue(Account.CREDIT_LIMIT_INFO, value)
        }
}
