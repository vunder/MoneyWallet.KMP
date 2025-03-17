package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.uuid.Uuid

class AccountEditViewModelUnitTest {
    private lateinit var accountFlow: MutableSharedFlow<Account?>
    private lateinit var savedStateHandlerMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory

    private lateinit var sut: AccountEditViewModel

    @BeforeTest
    fun setup() {
        accountFlow = MutableSharedFlow(1)
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { accountDao } returns mockk(relaxed = true) {
                every { getLive(any<Uuid>()) } returns accountFlow
            }
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        savedStateHandlerMock = SavedStateHandle()
        applicationPrefsAccessorMock = mockk(relaxed = true)
        transactionPrefsAccessorMock = mockk(relaxed = true)
        accountUiModelFactoryMock = mockk(relaxed = true)

        sut = AccountEditViewModel(
            databaseMock,
            transactionPrefsAccessorMock,
            mockk(relaxed = true),
            savedStateHandlerMock,
            mockk(relaxed = true),
            mockk(relaxed = true)
        )
    }

    @Test
    fun `setCurrencyId should set currency identifier`() {
        val id = Uuid.random()

        sut.setCurrencyId(id)

        assertEquals(id, savedStateHandlerMock["currency_id"])
    }

    @Test
    fun `save when name is empty does not trigger onSave`() = runTest {
        sut.setName(" ")

        var saved = false
        sut.save("") { saved = true }.join()

        assertFalse(saved)
    }

    @Test
    fun `save when name is empty should set error`() = runTest(UnconfinedTestDispatcher()) {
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
    fun `save should set not error`() = runTest(UnconfinedTestDispatcher()) {
        sut.setName("Foo")

        var error: AccountEditError? = null
        val d = async {
            sut.saveError.collect {
                error = it
            }
        }
        sut.save("") { }.join()

        assertEquals(AccountEditError.NoError, error)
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
        assertEquals(dbEntity.type, savedStateHandlerMock["type"])
        assertEquals(dbEntity.isOpen, savedStateHandlerMock["is_open"] ?: fail("is_open"))
        assertEquals(
            dbEntity.isConsiderBalance,
            savedStateHandlerMock["consider_balance"] ?: fail("consider_balance")
        )
        assertEquals(dbEntity.additionalInfo, savedStateHandlerMock["additional_info"])
        assertEquals(currencyId, savedStateHandlerMock["currency_id"])
    }
}