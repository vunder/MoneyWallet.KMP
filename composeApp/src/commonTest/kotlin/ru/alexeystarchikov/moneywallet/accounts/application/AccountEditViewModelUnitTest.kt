package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.uuid.Uuid

class AccountEditViewModelUnitTest {
    private lateinit var accountFlow: MutableSharedFlow<Account?>
    private lateinit var accountDaoMock: AccountDao
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var savedStateHandlerMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory
    private lateinit var platformMock: Platform

    private lateinit var sut: AccountEditViewModel

    @BeforeTest
    fun setup() {
        accountFlow = MutableSharedFlow(1)
        accountDaoMock = mock(MockMode.autofill) {
            every { getLive(any()) } returns accountFlow
        }
        transactionDaoMock = mock(MockMode.autofill) {
            everySuspend { getSplits(any()) } returns emptyList()
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { transactionDao } returns transactionDaoMock
            every { currencyRepo } returns mock(MockMode.autofill)
            every { tagDao } returns mock {
                everySuspend { getTags(any()) } returns emptyList()
            }
        }

        savedStateHandlerMock = SavedStateHandle()
        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill)
        accountUiModelFactoryMock = mock(MockMode.autofill)
        val dateFormatUseCaseMock = mock<DateFormatUseCase>() {
            every { invoke(any()) } calls { (date: LocalDateTime) -> FormattedDate(date, "") }
        }
        platformMock = mock()
        val now = LocalDateTime(2026, 6, 21, 18, 23)
        val timeServiceMock = mock<TimeService> {
            every { getLocalDateTime() } returns now
        }

        sut = AccountEditViewModel(
            databaseMock,
            transactionPrefsAccessorMock,
            mock(MockMode.autofill),
            savedStateHandlerMock,
            dateFormatUseCaseMock,
            mock(MockMode.autofill),
            platformMock,
            timeServiceMock
        )
    }

    @Test
    fun `setCurrencyId should set currency identifier`() {
        val id = Uuid.random()

        sut.setCurrencyId(id)

        assertEquals(id, savedStateHandlerMock.get<String>("currency_id")?.toUUID())
    }

    @Test
    fun `save when name is blank does not trigger onSave`() = runTest {
        sut.setName(" ")

        var saved = false
        val d = async {
            sut.saveError.collect {}
        }
        sut.save("") { saved = true }.join()

        assertFalse(saved)
        d.cancel()
    }

    @Test
    fun `save when name is blank should set error`() = runTest {
        sut.setName(" ")

        var error: AccountEditError? = null
        val d = async {
            sut.saveError.collect {
                error = it
            }
        }
        sut.save("") { }.join()

        assertEquals(AccountEditError.EmptyName, error)
        d.cancel()
    }

    @Test
    fun `save should trigger onSave`() = runTest {
        sut.setName("foo")

        var saved = false
        sut.save("") { saved = true }.join()

        assertTrue(saved)
    }

    @Test
    fun `save should set not error`() = runTest {
        sut.setName("Foo")

        var error: AccountEditError? = null
        val d = async {
            sut.saveError.collect {
                error = it
            }
        }
        sut.save("") { }.join()

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(500)
        }

        assertNull(error)
        d.cancel()
    }

    @Test
    fun `should set data from db entity`() = runTest {
        val currencyId = Uuid.random()
        val dbEntity = Account(
            name = "My account",
            type = AccountType.Deposit,
            description = "details",
            isOpen = true,
            isConsiderBalance = false,
            additionalInfo = "foo-boo-goo",
            currencyId = currencyId
        )
        accountFlow.emit(dbEntity)

        sut.setId(Uuid.random())

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertEquals(dbEntity.name, savedStateHandlerMock["name"])
        assertEquals(dbEntity.description, savedStateHandlerMock["description"])
        assertEquals(dbEntity.type, AccountType.valueOf(savedStateHandlerMock["type"]!!))
        assertEquals(dbEntity.isOpen, savedStateHandlerMock["is_open"] ?: fail("is_open"))
        assertEquals(
            dbEntity.isConsiderBalance,
            savedStateHandlerMock["consider_balance"] ?: fail("consider_balance")
        )
        assertEquals(dbEntity.additionalInfo, savedStateHandlerMock["additional_info"])
        assertEquals(currencyId, savedStateHandlerMock.get<String>("currency_id")?.toUUID())
    }

    @Test
    fun `should save image`() = runTest {
        sut.setName("123")
        sut.setImage(listOf<Byte>(1, 2, 3).toByteArray())

        sut.save("") {}.join()

        verifySuspend {
            accountDaoMock.addAccount(matches {
                it.image.contentEquals(listOf<Byte>(1, 2, 3).toByteArray())
            })
        }
    }

    @Test
    fun `should save description`() = runTest {
        sut.setName("123")
        sut.setType(AccountType.DebitCard)
        sut.setDescription("my account")

        sut.save("") {}.join()

        verifySuspend { accountDaoMock.addAccount(matches { it.description == "my account" }) }
    }

    @Test
    fun `should save type`() = runTest {
        sut.setName("123")
        AccountType.entries.forEach { type ->
            sut.setType(type)

            sut.save("") {}.join()

            verifySuspend { accountDaoMock.addAccount(matches { it.type == type }) }
        }
    }

    @Test
    fun `save add transaction when balance is 123_456`() = runTest {
        everySuspend { accountDaoMock.get(any()) } returns null
        everySuspend { transactionDaoMock.getLocation(any()) } returns null
        sut.setName("123")
        sut.setBalance(BigDecimal.fromDouble(123.456))

        sut.save("") {}.join()

        verifySuspend {
            transactionDaoMock.add(matches<Transaction> {
                it.amount == BigDecimal.fromDouble(
                    123.456
                )
            })
        }
    }

    @Test
    fun `save add transaction when balance is -42`() = runTest {
        everySuspend { accountDaoMock.get(any()) } returns null
        everySuspend { transactionDaoMock.getLocation(any()) } returns null
        sut.setName("123")
        sut.setBalance(BigDecimal.fromInt(-42))

        sut.save("") {}.join()

        verifySuspend {
            transactionDaoMock.add(matches<Transaction> {
                it.amount == BigDecimal.fromInt(
                    -42
                )
            })
        }
    }
}
