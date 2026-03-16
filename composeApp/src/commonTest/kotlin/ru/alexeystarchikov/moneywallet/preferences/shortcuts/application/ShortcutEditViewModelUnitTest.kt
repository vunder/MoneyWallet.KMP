package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.uuid.Uuid

class ShortcutEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var shortcutsProviderMock: ShortcutsProvider
    private lateinit var systemContactsProviderMock: SystemContactsProvider
    private lateinit var platformMock: Platform
    private lateinit var sut: ShortcutEditViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { tagDao } returns mock {
                every { allNamesFlow() } returns flowOf()
            }
        }

        applicationPrefsAccessorMock = mock()
        transactionPrefsAccessorMock = mock(MockMode.autofill)
        shortcutsProviderMock = mock()
        systemContactsProviderMock = mock()
        platformMock = mock()

        sut = ShortcutEditViewModel(
            savedStateHandleMock,
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            shortcutsProviderMock,
            systemContactsProviderMock,
            platformMock
        )
    }

    @Test
    fun `setReceiverId should set receiverId state`() {
        val id = Uuid.random()

        sut.setReceiverId(id)

        assertEquals(id.asString(), savedStateHandleMock["receiverId"])
    }

    @Test
    fun `setAccountId should set receiverId state`() {
        val id = Uuid.random()

        sut.setAccountId(id)

        assertEquals(id.asString(), savedStateHandleMock["accountId"])
    }

    @Test
    fun `setCategoryId should set categoryId state`() {
        val id = Uuid.random()

        sut.setCategoryId(id)

        assertEquals(id.asString(), savedStateHandleMock["categoryId"])
    }

    @Test
    fun `setCategoryId should remove transferAccountId state`() {
        savedStateHandleMock["transferAccountId"] = Uuid.random().asString()

        sut.setCategoryId(Uuid.random())

        assertFalse(savedStateHandleMock.contains("transferAccountId"))
    }

    @Test
    fun `setCategoryId should set categoryOrAccount to category`() {
        sut.setCategoryId(Uuid.random())

        assertEquals("category", savedStateHandleMock["categoryOrAccount"])
    }

    @Test
    fun `setTransferAccountId should set transferAccountId state`() {
        val id = Uuid.random()

        sut.setTransferAccountId(id)

        assertEquals(id.asString(), savedStateHandleMock["transferAccountId"])
    }

    @Test
    fun `setTransferAccountId should remove categoryId state`() {
        savedStateHandleMock["categoryId"] = Uuid.random().asString()

        sut.setTransferAccountId(Uuid.random())

        assertFalse(savedStateHandleMock.contains("categoryId"))
    }

    @Test
    fun `setTransferAccountId should set categoryOrAccount to account`() {
        sut.setTransferAccountId(Uuid.random())

        assertEquals("account", savedStateHandleMock["categoryOrAccount"])
    }

    @Test
    fun `setProjectId should set receiverId state`() {
        val id = Uuid.random()

        sut.setProjectId(id)

        assertEquals(id.asString(), savedStateHandleMock["projectId"])
    }

    @Test
    fun `setCanReadContacts should set can-read-contacts state`() {
        sut.setCanReadContacts(true)

        assertEquals(true, savedStateHandleMock["can-read-contacts"])
    }

    @Test
    fun `addTag should add tags`() {
        sut.addTag("t1")

        assertContentEquals(listOf("t1"), savedStateHandleMock["tags"])
    }

    @Test
    fun `addTag should append tags`() {
        sut.addTag("t1")
        sut.addTag("t2")
        sut.addTag("t3")

        assertEquals(listOf("t1", "t2", "t3"), savedStateHandleMock["tags"])
    }
}
