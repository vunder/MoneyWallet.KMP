package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Account
import javax.inject.Inject

class CreditCardAccountEditViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    eventBus: EventBus
) : AccountEditViewModel(database, eventBus) {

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

    private val mGracePeriodErrorFlow = MutableStateFlow(GracePeriodErrorType.NoError)
    private val mGracePeriodDayErrorFlow = MutableStateFlow(GracePeriodDayErrorType.NoError)

    val gracePeriodError = mGracePeriodErrorFlow.asStateFlow()
    val gracePeriodDayError = mGracePeriodDayErrorFlow.asStateFlow()

    fun setGracePeriodText(text: String) {
        text.toIntOrNull()?.let { value ->
            if (value < 0)
                mGracePeriodErrorFlow.tryEmit(GracePeriodErrorType.WrongPeriodValue)
            else
                mGracePeriodErrorFlow.tryEmit(GracePeriodErrorType.NoError)
            setAdditionalValue(Account.GRACE_PERIOD, value)
        } ?: run {
            mGracePeriodErrorFlow.tryEmit(GracePeriodErrorType.WrongNumber)
        }
    }

    fun setGracePeriodDayText(text: String) {
        text.toIntOrNull()?.let { value ->
            if (value < 1 || value > 31)
                mGracePeriodDayErrorFlow.tryEmit(GracePeriodDayErrorType.WrongDayValue)
            else
                mGracePeriodDayErrorFlow.tryEmit(GracePeriodDayErrorType.NoError)
            setAdditionalValue(Account.GRACE_PERIOD_DAY, value)
        } ?: run {
            mGracePeriodDayErrorFlow.tryEmit(GracePeriodDayErrorType.WrongNumber)
        }
    }
}
