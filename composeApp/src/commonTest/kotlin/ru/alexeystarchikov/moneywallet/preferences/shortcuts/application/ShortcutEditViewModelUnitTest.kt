package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ShortcutEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var shortcutsProviderMock: ShortcutsProvider
    private lateinit var systemContactsProviderMock: SystemContactsProvider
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

        sut = ShortcutEditViewModel(
            savedStateHandleMock,
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            shortcutsProviderMock,
            systemContactsProviderMock
        )
    }

    @Test
    fun `setReceiverId should set receiverId state`() {
        val id = Uuid.random()

        sut.setReceiverId(id)

        verify { savedStateHandleMock["receiverId"] = id }
    }

    @Test
    fun `setAccountId should set receiverId state`() {
        val id = Uuid.random()

        sut.setAccountId(id)

        verify { savedStateHandleMock["accountId"] = id }
    }

    @Test
    fun `setProjectId should set receiverId state`() {
        val id = Uuid.random()

        sut.setProjectId(id)

        verify { savedStateHandleMock["projectId"] = id }
    }

    @Test
    fun `setCanReadContacts should set can-read-contacts state`() {
        sut.setCanReadContacts(true)

        verify { savedStateHandleMock["can-read-contacts"] = true }
    }

    @Test
    fun `addTag should add tags`() {
        sut.addTag("t1")

        verify { savedStateHandleMock["tags"] = listOf("t1") }
    }

    @Test
    fun `addTag should append tags`() {
        sut.addTag("t1")
        sut.addTag("t2")
        sut.addTag("t3")

        assertEquals(listOf("t1", "t2", "t3"), savedStateHandleMock["tags"])
    }
}