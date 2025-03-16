package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import kotlin.test.*
import kotlin.uuid.Uuid

class ShortcutEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var shortcutsProviderMock: ShortcutsProvider
    private lateinit var systemContactsProviderMock: SystemContactsProvider
    private lateinit var tagsFlow: MutableStateFlow<List<String>>
    private lateinit var sut: ShortcutEditViewModel

    @BeforeTest
    fun setup() {
        tagsFlow = MutableStateFlow(emptyList())

        savedStateHandleMock = mockk(relaxed = true) {
            every { getStateFlow<List<String>>("tags", emptyList()) } returns tagsFlow
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        applicationPrefsAccessorMock = mockk()
        transactionPrefsAccessorMock = mockk(relaxed = true)
        shortcutsProviderMock = mockk()
        systemContactsProviderMock = mockk()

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
        every { savedStateHandleMock.set("tags", any<List<String>>()) } answers {
            tagsFlow.value = secondArg()
        }
        sut.addTag("t1")
        sut.addTag("t2")
        sut.addTag("t3")

        assertEquals(listOf("t1", "t2", "t3"), tagsFlow.value)
    }
}