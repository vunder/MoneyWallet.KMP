package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupEditViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var groupDetailsFlow: MutableSharedFlow<AccountGroupDetails?>
    private lateinit var savedStateHandlerMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory

    private lateinit var sut: AccountGroupEditViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        groupDetailsFlow = MutableSharedFlow(1)
        accountDaoMock = mockk(relaxed = true) {
            every { getGroupDetails(any<Uuid>()) } returns groupDetailsFlow
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { accountDao } returns accountDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        savedStateHandlerMock = SavedStateHandle()
        applicationPrefsAccessorMock = mockk(relaxed = true)
        transactionPrefsAccessorMock = mockk(relaxed = true)
        accountUiModelFactoryMock = mockk(relaxed = true)

        sut = AccountGroupEditViewModel(
            databaseMock,
            savedStateHandlerMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            accountUiModelFactoryMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `changed should be false by default`() {
        assertFalse(sut.changed.value)
    }

    @Test
    fun `changed should have state name 'changed'`() {
        savedStateHandlerMock["changed"] = true

        assertTrue(sut.changed.value)
    }

    @Test
    fun `setName should set changed`() {
        sut.setName("foo")

        assertTrue(sut.changed.value)
    }

    @Test
    fun `addAccount should set changed`() {
        sut.addAccount(Uuid.random())

        assertTrue(sut.changed.value)
    }

    @Test
    fun `addAccount should add account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandlerMock["accounts"] = listOf(id1)

        sut.addAccount(id2)

        assertEquals(listOf(id1, id2), savedStateHandlerMock["accounts"])
    }

    @Test
    fun `deleteAccount should set changed`() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandlerMock["accounts"] = listOf(id1, id2)

        sut.deleteAccount(id2)

        assertTrue(sut.changed.value)
    }

    @Test
    fun `deleteAccount should delete account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandlerMock["accounts"] = listOf(id1, id2)

        sut.deleteAccount(id2)

        assertEquals(listOf(id1), savedStateHandlerMock["accounts"])
    }

    @Test
    fun `applyOrder should set changed`() {
        sut.applyOrder(listOf(Uuid.random()))

        assertTrue(sut.changed.value)
    }

    @Test
    fun `discardChanges should unset changed`() {
        savedStateHandlerMock["changed"] = true

        sut.discardChanges()

        assertFalse(sut.changed.value)
    }

    @Test
    fun `should set name from db entity`() = runTest {
        val details = AccountGroupDetails().apply {
            accountsGroup = AccountsGroup(name = "My group")
            pairs = emptyList()
        }
        groupDetailsFlow.emit(details)

        sut.setGroupId(Uuid.random())

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertEquals("My group", savedStateHandlerMock["name"])
    }

    @Test
    fun `save should not get group when no changes`() {
        sut.save { }

        verify(exactly = 0) { accountDaoMock.getGroup(any<Uuid>()) }
    }
}