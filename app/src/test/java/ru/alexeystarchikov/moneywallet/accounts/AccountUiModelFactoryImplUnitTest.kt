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
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.FieldSource
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AccountUiModelFactoryImplUnitTest {
    private lateinit var accountDao: AccountDao
    private lateinit var accountDetailsFactory: AccountDetailsUseCaseFactory
    private lateinit var sut: AccountUiModelFactoryImpl

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDao = mockk<AccountDao> {
            every { hasProjection(any<Uuid>()) } returns flowOf(false)
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns this@AccountUiModelFactoryImplUnitTest.accountDao
//            every { dbMock.currencyDao } returns currencyDaoMock
//            every { dbMock.currencyRateDao } returns currencyRateDaoMock
        }

        val accountDetailsUseCaseMock = mockk<AccountDetailsUseCase> {
            coEvery { this@mockk.invoke(any<Account>(), any<Currency>()) } returns emptyList()
        }
        accountDetailsFactory = mockk<AccountDetailsUseCaseFactory> {
            every { get(any<AccountType>()) } returns accountDetailsUseCaseMock
        }

        sut = AccountUiModelFactoryImpl(
            MoneyWalletDatabase(dbMock),
            accountDetailsFactory
        )
    }

    @Test
    fun should_create_credit_card() = runTest {
        val result = sut.create(Account(type = AccountType.CreditCard), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.CreditCardAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_debit_card() = runTest {
        val result = sut.create(Account(type = AccountType.DebitCard), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.DebitCardAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_loan() = runTest {
        val result = sut.create(Account(type = AccountType.Loan), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.LoanAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_bank_account() = runTest {
        val result = sut.create(Account(type = AccountType.BankAccount), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_cash() = runTest {
        val result = sut.create(Account(type = AccountType.Cash), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_credit() = runTest {
        val result = sut.create(Account(type = AccountType.Credit), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_deposit() = runTest {
        val result = sut.create(Account(type = AccountType.Deposit), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_other() = runTest {
        val result = sut.create(Account(type = AccountType.Other), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_create_generic_for_investments() = runTest {
        val result = sut.create(Account(type = AccountType.Investments), Currency.UNKNOWN)

        Assertions.assertInstanceOf(AccountUiModel.GenericAccountUiModel::class.java, result)
    }

    @Test
    fun should_has_zero_available_for_credit_card_without_limit() = runTest {
        val result = sut.create(
            Account(type = AccountType.CreditCard, balance = BigDecimal(17)),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        Assertions.assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "0.0", "-3.637978807091713E-12", "1.1641532182693481E-10"])
    fun should_has_zero_available_for_credit_card_with_zero_limit(value: String) = runTest {
        val result = sut.create(
            Account(
                type = AccountType.CreditCard,
                balance = BigDecimal(17),
                additionalInfo = Account.CREDIT_LIMIT_INFO + "=" + value
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        Assertions.assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @Test
    fun should_has_available_for_credit_card() = runTest {
        val result = sut.create(
            Account(
                type = AccountType.CreditCard,
                balance = BigDecimal(-17),
                additionalInfo = Account.CREDIT_LIMIT_INFO + "=-50"
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        Assertions.assertEquals(33.0, result.available.value.toDouble())
    }

    @Test
    fun should_has_zero_available_for_debit_card_without_limit() = runTest {
        val result = sut.create(
            Account(type = AccountType.DebitCard, balance = BigDecimal(17)),
            Currency.UNKNOWN
        ) as AccountUiModel.DebitCardAccountUiModel

        Assertions.assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "0.0", "-3.637978807091713E-12", "1.1641532182693481E-10"])
    fun should_has_zero_available_for_debit_card_with_zero_limit(value: String) = runTest {
        val result = sut.create(
            Account(
                type = AccountType.DebitCard,
                balance = BigDecimal(17),
                additionalInfo = Account.OVERDRAFT_INFO + "=" + value
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.DebitCardAccountUiModel

        Assertions.assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @Test
    fun should_has_available_for_debit_card() = runTest {
        val result = sut.create(
            Account(
                type = AccountType.DebitCard,
                balance = BigDecimal(5),
                additionalInfo = Account.OVERDRAFT_INFO + "=50"
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.DebitCardAccountUiModel

        Assertions.assertEquals(55.0, result.available.value.toDouble())
    }

    @ParameterizedTest
    @ValueSource(doubles = [0.0, -3.637978807091713E-12, 1.1641532182693481E-10])
    fun should_has_owe_null_for_loan_when_balance_is_zero(value: Double) = runTest {
        val result = sut.create(
            Account(type = AccountType.Loan, balance = BigDecimal(value)),
            Currency.UNKNOWN
        ) as AccountUiModel.LoanAccountUiModel

        Assertions.assertNull(result.owe)
    }

    @Test
    fun should_has_owe_true_for_loan_when_balance_is_positive() = runTest {
        val result = sut.create(
            Account(type = AccountType.Loan, balance = BigDecimal(123)),
            Currency.UNKNOWN
        ) as AccountUiModel.LoanAccountUiModel

        Assertions.assertTrue(result.owe!!)
    }

    @Test
    fun should_has_owe_true_for_loan_when_balance_is_negative() = runTest {
        val result = sut.create(
            Account(type = AccountType.Loan, balance = BigDecimal(-123)),
            Currency.UNKNOWN
        ) as AccountUiModel.LoanAccountUiModel

        Assertions.assertFalse(result.owe!!)
    }

    @ParameterizedTest
    @ValueSource(ints = [5, -10])
    fun `should set hasInterest for BankAccount and none-zero interest`(rate: Int) = runTest {
        val result = sut.create(
            Account(
                type = AccountType.BankAccount,
                additionalInfo = "${Account.INTEREST_RATE_INFO}=$rate"
            ),
            Currency.UNKNOWN
        )

        Assertions.assertTrue(result.hasInterest)
    }

    @ParameterizedTest
    @EnumSource(value = AccountType::class)
    fun `should not set hasInterest for any account and zero interest`(accountType: AccountType) =
        runTest {
            val result = sut.create(
                Account(type = accountType, additionalInfo = "${Account.INTEREST_RATE_INFO}=0"),
                Currency.UNKNOWN
            )

            Assertions.assertFalse(result.hasInterest)
        }

    @ParameterizedTest
    @FieldSource("NoneBankWithInterest")
    fun `should not set hasInterest for none-BankAccount and none-zero interest`(
        accountType: AccountType,
        rate: Int
    ) =
        runTest {
            val result = sut.create(
                Account(type = accountType, additionalInfo = "${Account.INTEREST_RATE_INFO}=$rate"),
                Currency.UNKNOWN
            )

            Assertions.assertFalse(result.hasInterest)
        }

    companion object {
        val NoneBankWithInterest =
            (
                    AccountType.entries
                        .filter { it != AccountType.BankAccount }
                        .map { Arguments.of(it, 10) }
                            +
                            AccountType.entries
                                .filter { it != AccountType.BankAccount }
                                .map { Arguments.of(it, -10) }
                    )
    }
}
