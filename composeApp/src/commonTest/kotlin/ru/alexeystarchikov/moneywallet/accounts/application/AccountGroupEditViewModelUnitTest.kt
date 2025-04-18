package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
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
        accountDaoMock = mock(MockMode.autofill) {
            every { getGroupDetails(any<Uuid>()) } returns groupDetailsFlow
            every { all } returns flowOf()
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns mock {
                every { observeAll } returns flowOf()
            }
        }

        savedStateHandlerMock = SavedStateHandle()
        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill)
        accountUiModelFactoryMock = mock(MockMode.autofill)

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
        savedStateHandlerMock["accounts"] = listOf(id1.asString())

        sut.addAccount(id2)

        assertContentEquals(
            listOf(id1.asString(), id2.asString()),
            savedStateHandlerMock["accounts"]
        )
    }

    @Test
    fun `deleteAccount should set changed`() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandlerMock["accounts"] = listOf(id1.asString(), id2.asString())

        sut.deleteAccount(id2)

        assertTrue(sut.changed.value)
    }

    @Test
    fun `deleteAccount should delete account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandlerMock["accounts"] = listOf(id1.asString(), id2.asString())

        sut.deleteAccount(id2)

        assertContentEquals(listOf(id1.asString()), savedStateHandlerMock["accounts"])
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
    fun `should set ordered accounts from db entity`() = runTest {
        val accountId1 = Uuid.random()
        val accountId2 = Uuid.random()
        val details = AccountGroupDetails().apply {
            accountsGroup = AccountsGroup(name = "My group")
            pairs = listOf(
                AccountGroupPair(accountId = accountId1, accountGroupId = Uuid.random(), order = 2),
                AccountGroupPair(accountId = accountId2, accountGroupId = Uuid.random(), order = 1)
            )
        }
        groupDetailsFlow.emit(details)

        sut.setGroupId(Uuid.random())

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(1000)
        }

        assertContentEquals(
            listOf(accountId2.asString(), accountId1.asString()),
            savedStateHandlerMock["accounts"]
        )
    }

    @Test
    fun `save should not get group when no changes`() {
        sut.save { }

        verify(VerifyMode.exactly(0)) { accountDaoMock.getGroup(any<Uuid>()) }
    }
}