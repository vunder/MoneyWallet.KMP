package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountUiModelFactoryImplUnitTest {
    private lateinit var accountDao: AccountDao
    private lateinit var accountDetailsFactory: AccountDetailsUseCaseFactory
    private lateinit var platformMock: Platform
    private lateinit var preferencesMock: TransactionPreferenceAccessor
    private lateinit var crashLoggerMock: CrashLogger
    private lateinit var sut: AccountUiModelFactoryImpl

    @BeforeTest
    fun setup() {
        accountDao = mock {
            every { hasProjection(any()) } returns flowOf(false)
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns this@AccountUiModelFactoryImplUnitTest.accountDao
//            every { dbMock.currencyDao } returns currencyDaoMock
//            every { dbMock.currencyRateDao } returns currencyRateDaoMock
        }

        val accountDetailsUseCaseMock = mock<AccountDetailsUseCase>()
        everySuspend {
            accountDetailsUseCaseMock.invoke(any(), any())
        } returns emptyList()

        accountDetailsFactory = mock {
            every { get(any()) } returns accountDetailsUseCaseMock
        }

        platformMock = mock {
            every {
                formatNumber(
                    any(),
                    any()
                )
            } calls { (value: Double, _: Int?) -> value.toString() }
        }
        preferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }
        crashLoggerMock = mock()

        sut = AccountUiModelFactoryImpl(
            databaseMock,
            accountDetailsFactory,
            platformMock,
            preferencesMock,
            crashLoggerMock
        )
    }

    @Test
    fun should_create_credit_card() = runTest {
        val result = sut.create(Account(type = AccountType.CreditCard), Currency.UNKNOWN)

        assertIs<AccountUiModel.CreditCardAccountUiModel>(result)
    }

    @Test
    fun should_create_debit_card() = runTest {
        val result = sut.create(Account(type = AccountType.DebitCard), Currency.UNKNOWN)

        assertIs<AccountUiModel.DebitCardAccountUiModel>(result)
    }

    @Test
    fun should_create_loan() = runTest {
        val result = sut.create(Account(type = AccountType.Loan), Currency.UNKNOWN)

        assertIs<AccountUiModel.LoanAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_bank_account() = runTest {
        val result = sut.create(Account(type = AccountType.BankAccount), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_cash() = runTest {
        val result = sut.create(Account(type = AccountType.Cash), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_credit() = runTest {
        val result = sut.create(Account(type = AccountType.Credit), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_deposit() = runTest {
        val result = sut.create(Account(type = AccountType.Deposit), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_other() = runTest {
        val result = sut.create(Account(type = AccountType.Other), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_create_generic_for_investments() = runTest {
        val result = sut.create(Account(type = AccountType.Investments), Currency.UNKNOWN)

        assertIs<AccountUiModel.GenericAccountUiModel>(result)
    }

    @Test
    fun should_has_zero_available_for_credit_card_without_limit() = runTest {
        val result = sut.create(
            Account(type = AccountType.CreditCard, balance = BigDecimal.fromInt(17)),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @Test
    fun should_has_zero_available_for_credit_card_with_zero_limit() = runTest {
        listOf("0", "0.0", "-3.637978807091713E-12", "1.1641532182693481E-10").forEach { value ->
            val result = sut.create(
                Account(
                    type = AccountType.CreditCard,
                    balance = BigDecimal.fromInt(17),
                    additionalInfo = Account.CREDIT_LIMIT_INFO + "=" + value
                ),
                Currency.UNKNOWN
            ) as AccountUiModel.CreditCardAccountUiModel

            assertEquals(BigDecimal.ZERO, result.available.value)
        }
    }

    @Test
    fun should_has_available_for_credit_card() = runTest {
        val result = sut.create(
            Account(
                type = AccountType.CreditCard,
                balance = BigDecimal.fromInt(-17),
                additionalInfo = Account.CREDIT_LIMIT_INFO + "=-50"
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        assertEquals(33.0, result.available.value.doubleValue())
    }

    @Test
    fun should_has_zero_available_for_debit_card_without_limit() = runTest {
        val result = sut.create(
            Account(type = AccountType.DebitCard, balance = BigDecimal.fromInt(17)),
            Currency.UNKNOWN
        ) as AccountUiModel.DebitCardAccountUiModel

        assertEquals(BigDecimal.ZERO, result.available.value)
    }

    @Test
    fun should_has_zero_available_for_debit_card_with_zero_limit() = runTest {
        listOf("0", "0.0", "-3.637978807091713E-12", "1.1641532182693481E-10").forEach { value ->
            val result = sut.create(
                Account(
                    type = AccountType.DebitCard,
                    balance = BigDecimal.fromInt(17),
                    additionalInfo = Account.OVERDRAFT_INFO + "=" + value
                ),
                Currency.UNKNOWN
            ) as AccountUiModel.DebitCardAccountUiModel

            assertEquals(BigDecimal.ZERO, result.available.value)
        }
    }

    @Test
    fun should_has_available_for_debit_card() = runTest {
        val result = sut.create(
            Account(
                type = AccountType.DebitCard,
                balance = BigDecimal.fromInt(5),
                additionalInfo = Account.OVERDRAFT_INFO + "=50"
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.DebitCardAccountUiModel

        assertEquals(55.0, result.available.value.doubleValue())
    }

    @Test
    fun should_has_owe_null_for_loan_when_balance_is_zero() = runTest {
        listOf(0.0, -3.637978807091713E-12, 1.1641532182693481E-10).forEach { value ->
            val result = sut.create(
                Account(type = AccountType.Loan, balance = BigDecimal.fromDouble(value)),
                Currency.UNKNOWN
            ) as AccountUiModel.LoanAccountUiModel

            assertNull(result.owe)
        }
    }

    @Test
    fun should_has_owe_true_for_loan_when_balance_is_positive() = runTest {
        val result = sut.create(
            Account(type = AccountType.Loan, balance = BigDecimal.fromInt(123)),
            Currency.UNKNOWN
        ) as AccountUiModel.LoanAccountUiModel

        assertTrue(result.owe!!)
    }

    @Test
    fun should_has_owe_true_for_loan_when_balance_is_negative() = runTest {
        val result = sut.create(
            Account(type = AccountType.Loan, balance = BigDecimal.fromInt(-123)),
            Currency.UNKNOWN
        ) as AccountUiModel.LoanAccountUiModel

        assertFalse(result.owe!!)
    }

    @Test
    fun `should set hasInterest for BankAccount and none-zero interest`() = runTest {
        listOf(5, -10).forEach { rate ->
            val result = sut.create(
                Account(
                    type = AccountType.BankAccount,
                    additionalInfo = "${Account.INTEREST_RATE_INFO}=$rate"
                ),
                Currency.UNKNOWN
            )

            assertTrue(result.hasInterest)
        }
    }

    @Test
    fun `should not set hasInterest for any account and zero interest`() = runTest {
        AccountType.entries.forEach { accountType ->
            val result = sut.create(
                Account(type = accountType, additionalInfo = "${Account.INTEREST_RATE_INFO}=0"),
                Currency.UNKNOWN
            )

            assertFalse(result.hasInterest)
        }
    }

    @Test
    fun `should not set hasInterest for none-BankAccount and none-zero interest`() = runTest {
        (AccountType.entries
            .filter { it != AccountType.BankAccount }
            .map { it to 10 }
                +
                AccountType.entries
                    .filter { it != AccountType.BankAccount }
                    .map { it to -10 }
                ).forEach { (accountType, rate) ->

                val result = sut.create(
                    Account(
                        type = accountType,
                        additionalInfo = "${Account.INTEREST_RATE_INFO}=$rate"
                    ),
                    Currency.UNKNOWN
                )

                assertFalse(result.hasInterest)
            }
    }

    @Test
    fun `should not throw when calculating credit usage for CreditCard`() = runTest {
        val result = sut.create(
            Account(
                type = AccountType.CreditCard,
                balance = BigDecimal.fromInt(-2),
                additionalInfo = AccountHelper.setValue(
                    null,
                    Account.CREDIT_LIMIT_INFO,
                    BigDecimal.fromInt(-3)
                )
            ),
            Currency.UNKNOWN
        ) as AccountUiModel.CreditCardAccountUiModel

        assertNotNull(result.creditUsage)
        assertEquals(0.667, result.creditUsage.toDouble(), 0.01)
    }

    @Test
    fun `credit usage should be the used share of the limit`() = runTest {
        listOf(
            0 to 0f, // unused
            100 to 0f, // own money on the card
            -450 to 0.09f,
            -5000 to 1f,
            -6000 to 1.2f // over the limit keeps growing
        ).forEach { (balance, expected) ->
            val result = sut.create(
                Account(
                    type = AccountType.CreditCard,
                    balance = BigDecimal.fromInt(balance),
                    additionalInfo = Account.CREDIT_LIMIT_INFO + "=-5000"
                ),
                Currency.UNKNOWN
            ) as AccountUiModel.CreditCardAccountUiModel

            assertEquals(expected, assertNotNull(result.creditUsage), 1e-4f, "balance $balance")
        }
    }

    @Test
    fun `should create credit card`() = runTest {
        listOf(
            Triple(
                "{\"significand\":{\"magnitude\":[8788701000000000],\"sign\":\"NEGATIVE\"},\"exponent\":5,\"decimalMode\":{\"decimalPrecision\":16,\"roundingMode\":\"ROUND_HALF_AWAY_FROM_ZERO\",\"scale\":10}}",
                "CreditLimit=-900000.0&GracePeriod=180",
                0.9765f
            ),
            Triple(
                "{\"significand\":{\"magnitude\":[1506558700000000],\"sign\":\"NEGATIVE\"},\"exponent\":5,\"decimalMode\":{\"decimalPrecision\":16,\"roundingMode\":\"ROUND_HALF_AWAY_FROM_ZERO\",\"scale\":10}}",
                "CreditLimit=-166000.0&GracePeriod=120",
                0.9076f
            ),
        ).forEach { (jsonBalance, info, expected) ->
            val accountBalance = jsonBalance.convertToBigDecimal()
            val result = sut.create(
                Account(
                    type = AccountType.CreditCard,
                    balance = accountBalance,
                    additionalInfo = info
                ),
                Currency.UNKNOWN.copy(isMain = true, digits = 2)
            ) as AccountUiModel.CreditCardAccountUiModel

            assertNotNull(result.creditUsage)
            assertEquals(expected, result.creditUsage, 1e-4f)
        }
    }
}
