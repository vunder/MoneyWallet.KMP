package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.junit.rules.TestRule
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService

@ExperimentalCoroutinesApi
class CreditCardAccountDetailsViewModelUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: CreditCardAccountDetailsViewModel
    private val account = Account()
    private val currency = Currency()
    private val accountWithCurrency = AccountWithCurrency().apply {
        account = this@CreditCardAccountDetailsViewModelUnitTest.account
        currency = this@CreditCardAccountDetailsViewModelUnitTest.currency
    }

    @get:Rule
    var rule: TestRule = InstantTaskExecutorRule()

    @Before
    fun prepare() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(AccountDao::class.java)
        Mockito.`when`(daoMock.getWithCurrencyFlow(emptyGuid()))
            .thenReturn(flowOf(accountWithCurrency))
        Mockito.`when`(dbMock.accountDao).thenReturn(daoMock)

        timeServiceMock = Mockito.mock(TimeService::class.java)

        sut = CreditCardAccountDetailsViewModel(MoneyWalletDatabase(dbMock), timeServiceMock)
    }

    @Test
    fun mapAdditionalDetails_shouldHaveNoGraceInformation_whenGracePeriodIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=0&" + Account.GRACE_PERIOD_DAY + "=10"

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertFalse(details.containsKey(Account.GRACE_PERIOD))
    }

    @Test
    fun mapAdditionalDetails_shouldHaveNoGraceInformation_whenGraceDayIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=0"

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertFalse(details.containsKey(Account.GRACE_PERIOD))
    }
}
