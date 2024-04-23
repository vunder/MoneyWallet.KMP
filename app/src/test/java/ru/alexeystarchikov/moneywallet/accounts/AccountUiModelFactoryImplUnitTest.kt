package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class AccountUiModelFactoryImplUnitTest {
    private lateinit var accountDao: AccountDao
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var accountDetailsFactory: AccountDetailsUseCaseFactory
    private lateinit var sut: AccountUiModelFactoryImpl

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDao = mockk<AccountDao> {
            every { hasProjection(any<UUID>()) } returns flowOf(false)
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns this@AccountUiModelFactoryImplUnitTest.accountDao
//            every { dbMock.currencyDao } returns currencyDaoMock
//            every { dbMock.currencyRateDao } returns currencyRateDaoMock
        }

        preferenceAccessor = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimals } returns false
        }

        accountDetailsFactory = mockk<AccountDetailsUseCaseFactory> {
            every { get(any<AccountType>()) } returns mockk<AccountDetailsUseCase> {
                coEvery { this@mockk.invoke(any<Account>(), any<Currency>()) } returns emptyList()
            }
        }

        sut = AccountUiModelFactoryImpl(
            MoneyWalletDatabase(dbMock),
            preferenceAccessor,
            accountDetailsFactory
        )
    }

    @Test
    fun should_create_credit_card() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.CreditCard)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.CreditCardAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_debit_card() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.DebitCard)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.DebitCardAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_loan() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Loan)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.LoanAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_bank_account() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.BankAccount)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_cash() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Cash)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_credit() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Credit)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_deposit() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Deposit)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_other() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Other)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_investments() = runTest {
        val result = sut.create(AccountWithCurrency().apply {
            account = Account(type = AccountType.Investments)
            currency = Currency.UNKNOWN
        })

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }
}
