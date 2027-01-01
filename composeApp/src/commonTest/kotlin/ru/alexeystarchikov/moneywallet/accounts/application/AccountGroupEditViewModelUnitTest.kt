package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.matcher.matches
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountGroupEditError
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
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
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupEditViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var groupDetailsFlow: MutableSharedFlow<AccountGroupDetails?>
    private lateinit var savedStateHandlerMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory

    private lateinit var sut: AccountGroupEditViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        groupDetailsFlow = MutableSharedFlow(1)
        accountDaoMock = mock(MockMode.autofill) {
            every { getGroupDetails(any()) } returns groupDetailsFlow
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
        accountUiModelFactoryMock = mock(MockMode.autofill)

        sut = AccountGroupEditViewModel(
            databaseMock,
            savedStateHandlerMock,
            applicationPrefsAccessorMock,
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

    private fun details(name: String, vararg accountIds: Uuid) = AccountGroupDetails().apply {
        accountsGroup = AccountsGroup(name = name)
        pairs = accountIds.mapIndexed { index, id ->
            AccountGroupPair(accountId = id, accountGroupId = Uuid.random(), order = index)
        }
    }

    private suspend fun waitForName(name: String) = withContext(Dispatchers.Default) {
        withTimeout(5.seconds) { sut.name.first { it == name } }
    }

    @Test
    fun `changes of the group in the database should not replace unsaved edits`() = runTest {
        val accountId = Uuid.random()
        groupDetailsFlow.emit(details("My group", accountId))
        sut.setGroupId(Uuid.random())
        waitForName("My group")
        sut.setName("Edited")

        groupDetailsFlow.emit(details("From sync"))
        withContext(Dispatchers.Default) { delay(200) }

        assertEquals("Edited", sut.name.value)
        assertContentEquals(listOf(accountId.asString()), savedStateHandlerMock["accounts"])
    }

    @Test
    fun `discardChanges should restore the saved group`() = runTest {
        val accountId = Uuid.random()
        groupDetailsFlow.emit(details("My group", accountId))
        sut.setGroupId(Uuid.random())
        waitForName("My group")
        sut.setName("Edited")
        sut.deleteAccount(accountId)

        sut.discardChanges()

        assertEquals("My group", sut.name.value)
        assertContentEquals(listOf(accountId.asString()), savedStateHandlerMock["accounts"])
    }

    @Test
    fun `discardChanges should clear a new group`() {
        sut.setName("Edited")
        sut.addAccount(Uuid.random())

        sut.discardChanges()

        assertEquals("", sut.name.value)
        assertContentEquals(emptyList<String>(), savedStateHandlerMock["accounts"])
    }

    @Test
    fun `isDeleted should be set when the open group is deleted`() = runTest {
        groupDetailsFlow.emit(details("My group"))
        sut.setGroupId(Uuid.random())
        waitForName("My group")
        assertFalse(sut.isDeleted.value)

        groupDetailsFlow.emit(null)

        withContext(Dispatchers.Default) { withTimeout(5.seconds) { sut.isDeleted.first { it } } }
    }

    @Test
    fun `save should not get group when no changes`() {
        sut.save { }

        verify(VerifyMode.not) { accountDaoMock.getGroup(any()) }
    }

    @Test
    fun `save should call onSave without db writes when nothing changed`() = runTest {
        var saved = false

        sut.save { saved = true }.join()

        assertTrue(saved)
        verifySuspend(VerifyMode.not) { accountDaoMock.addGroup(any()) }
    }

    @Test
    fun `save should send EmptyName error when name is blank`() = runTest {
        sut.setName("   ")
        val error = async(Dispatchers.Default) { sut.errors.first() }

        sut.save { }.join()

        assertEquals(AccountGroupEditError.EmptyName, error.await())
    }

    @Test
    fun `save should create new group with ordered pairs`() = runTest {
        val accountId = Uuid.random()
        var saved = false
        sut.setName("Savings")
        sut.addAccount(accountId)

        sut.save { saved = true }.join()

        verifySuspend { accountDaoMock.addGroup(matches<AccountsGroup> { it.name == "Savings" }) }
        verifySuspend {
            accountDaoMock.addPair(matches { it.accountId == accountId && it.order == 0 })
        }
        assertTrue(saved)
    }

    @Test
    fun `save should update existing group and replace its pairs`() = runTest {
        val groupId = Uuid.random()
        val accountId = Uuid.random()
        every { accountDaoMock.getGroup(groupId) } returns flowOf(
            AccountsGroup(id = groupId, name = "old")
        )
        sut.setGroupId(groupId)
        sut.setName("new")
        sut.addAccount(accountId)

        sut.save { }.join()

        verifySuspend { accountDaoMock.update(matches<AccountsGroup> { it.id == groupId && it.name == "new" }) }
        verifySuspend { accountDaoMock.clearGroup(groupId) }
        verifySuspend {
            accountDaoMock.addPair(matches { it.accountGroupId == groupId && it.accountId == accountId })
        }
    }

    @Test
    fun `save should not call onSave when existing group is missing`() = runTest {
        val groupId = Uuid.random()
        every { accountDaoMock.getGroup(groupId) } returns flowOf(null)
        sut.setGroupId(groupId)
        sut.setName("new")
        var saved = false

        sut.save { saved = true }.join()

        assertFalse(saved)
        verifySuspend(VerifyMode.not) { accountDaoMock.clearGroup(any()) }
    }
}
