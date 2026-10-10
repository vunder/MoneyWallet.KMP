package ru.alexeystarchikov.moneywallet.accounts.application

import dev.mokkery.MockMode
import dev.mokkery.matcher.any
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class InterestRateSetupViewModelUnitTest {
    private lateinit var useCaseMock: SetAccountInterestInfoUseCase
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: InterestRateSetupViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        useCaseMock = mock(MockMode.autofill)
        accountDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
        }
        sut = InterestRateSetupViewModel(useCaseMock, databaseMock)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should do nothing and not call onDone when account id is empty`() = runTest {
        var done = false

        sut.setupInterestRatePayments(emptyGuid(), 1, 0, 0) { done = true }.join()

        assertFalse(done)
        verifySuspend(VerifyMode.not) { useCaseMock.invoke(any(), any(), any(), any()) }
    }

    @Test
    fun `should update account when schedule changed`() = runTest {
        val accountId = Uuid.new()
        val account = Account(id = accountId)
        everySuspend { useCaseMock.invoke(accountId, 5, 8, 0) } returns true
        everySuspend { accountDaoMock.get(accountId) } returns account
        var done = false

        sut.setupInterestRatePayments(accountId, 5, 8, 0) { done = true }.join()

        verifySuspend { accountDaoMock.update(account) }
        assertTrue(done)
    }

    @Test
    fun `should not update account when schedule unchanged but still call onDone`() = runTest {
        val accountId = Uuid.new()
        everySuspend { useCaseMock.invoke(accountId, 5, 8, 0) } returns false
        var done = false

        sut.setupInterestRatePayments(accountId, 5, 8, 0) { done = true }.join()

        verifySuspend(VerifyMode.not) { accountDaoMock.update(any<Account>()) }
        assertTrue(done)
    }
}
