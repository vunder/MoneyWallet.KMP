package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.BeforeTest

class AccountGroupListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountGroupListViewModel
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private val _groupsWithDetails = MutableSharedFlow<List<AccountGroupDetails>>(replay = 2)

    @BeforeTest
    fun setup() {
        accountDaoMock = mockk<AccountDao>(relaxed = true) {
            every { groupsWithDetails() } returns _groupsWithDetails
        }

        currencyDaoMock = mockk<CurrencyDao>()
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(Currency(isMain = true)))

        currencyRateDaoMock = mockk<CurrencyRateDao>()
        every { currencyRateDaoMock.latestRates() } returns flowOf(listOf(CurrencyRate(rate = 1.0)))

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns accountDaoMock
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        preferenceAccessor = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        accountUiModelFactory = mockk<AccountUiModelFactory> {
            coEvery { create(any<Account>(), any<Currency>()) } answers {
                val account = firstArg<Account>()
                mockk<AccountUiModel> {
                    every { balance } returns AccountBalance(account.balance ?: BigDecimal.ZERO, "")
                }
            }
        }

        sut = AccountGroupListViewModel(
            databaseMock,
            preferenceAccessor,
            accountUiModelFactory
        )
    }
}
