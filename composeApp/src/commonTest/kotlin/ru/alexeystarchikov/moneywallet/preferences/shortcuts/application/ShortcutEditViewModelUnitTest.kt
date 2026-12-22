package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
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
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ShortcutEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var shortcutsProvider: FakeShortcutsProvider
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
        transactionPrefsAccessorMock = mock(MockMode.autofill) {
            every { fieldsOrderFlow } returns flowOf(emptyList())
            every { useContactsFlow } returns flowOf(false)
        }
        shortcutsProvider = FakeShortcutsProvider()
        systemContactsProviderMock = mock()
        platformMock = mock()

        sut = ShortcutEditViewModel(
            savedStateHandleMock,
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            shortcutsProvider,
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

    @Test
    fun `setShortcutId should keep edits when the same shortcut is set again`() {
        shortcutsProvider.stored += ShortcutsInfo(
            "s1", "Coffee", null, Transaction(amount = BigDecimal.fromInt(-5))
        )
        sut.setShortcutId("s1")
        sut.setAmount(BigDecimal.fromInt(-7))

        sut.setShortcutId("s1")

        assertEquals(BigDecimal.fromInt(-7), sut.amount)
    }

    @Test
    fun `saveShortcut should store the changed confirmation`() {
        shortcutsProvider.stored += ShortcutsInfo("s1", "Coffee", null)
        sut.setShortcutId("s1")

        sut.setConfirmed(true)
        sut.saveShortcut()

        assertTrue(shortcutsProvider.getById("s1")!!.transaction.isConfirmed)
    }

    @Test
    fun `saveShortcut should store the edited texts`() {
        shortcutsProvider.stored += ShortcutsInfo("s1", "Coffee", null)
        sut.setShortcutId("s1")

        sut.setShortText("Tea")
        sut.setLongText("Green tea")
        sut.setMemo(" with lemon ")
        sut.setContact("John")
        sut.saveShortcut()

        val saved = shortcutsProvider.getById("s1")!!
        assertEquals("Tea", saved.shortText)
        assertEquals("Green tea", saved.longText)
        assertEquals("with lemon", saved.transaction.memo)
        assertEquals("John", saved.transaction.contact)
    }

    @Test
    fun `setShortcutId should show empty texts when the shortcut has none`() {
        shortcutsProvider.stored += ShortcutsInfo("s1", "Coffee", null)

        sut.setShortcutId("s1")

        assertEquals("", sut.longText.value)
        assertEquals("", sut.memoText.value)
        assertEquals("", sut.contactText.value)
    }

    @Test
    fun `saveShortcut should add a new shortcut when there is no id`() {
        sut.setShortText("Coffee")

        assertTrue(sut.saveShortcut())

        assertEquals(listOf("Coffee"), shortcutsProvider.stored.map { it.shortText })
    }

    @Test
    fun `saveShortcut should not save a shortcut without a short title`() {
        assertFalse(sut.saveShortcut())

        assertTrue(shortcutsProvider.stored.isEmpty())
    }
}

private class FakeShortcutsProvider : ShortcutsProvider {
    val stored = mutableListOf<ShortcutsInfo>()

    override fun shortcutsSupported() = true
    override fun pinningSupported() = true
    override fun getShortcuts(): List<ShortcutsInfo> = stored
    override fun getById(id: String) = stored.find { it.id == id }
    override fun canAddMoreShortcuts() = true
    override fun pin(id: String) = Unit

    override fun add(
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ): String {
        val id = "new-${stored.size}"
        stored += ShortcutsInfo(id, shortText, longText, transaction, tags?.filterNotNull())
        return id
    }

    override fun update(
        id: String,
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ) {
        remove(id)
        stored += ShortcutsInfo(id, shortText, longText, transaction, tags?.filterNotNull())
    }

    override fun remove(id: String) {
        stored.removeAll { it.id == id }
    }

    override fun installQrCodeScanShortcut() = Unit
    override fun removeQrCodeScanShortcut() = Unit
}
