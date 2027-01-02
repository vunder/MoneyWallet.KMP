package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.uuid.Uuid

class ApplicationPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var platformMock: Platform

    private lateinit var sut: ApplicationPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        platformMock = mock(MockMode.autofill)

        sut = ApplicationPreferenceAccessorImpl(dataStoreFactoryMock, platformMock, mock())
    }

    @Test
    fun `isRussian should be true for 'ru' language`() = runTest {
        every { platformMock.language } returns "ru"

        assertTrue(sut.isRussian)
    }

    @Test
    fun `isRussian should be true for 'ru' country`() = runTest {
        every { platformMock.country } returns "ru"

        assertTrue(sut.isRussian)
    }

    @Test
    fun `isRussian should be false`() = runTest {
        every { platformMock.language } returns "1"
        every { platformMock.country } returns "2"

        assertFalse(sut.isRussian)
    }

    @Test
    fun `setTheme should set dark theme`() = runTest {
        sut.setTheme(Theme.Dark)

        assertEquals(
            "Dark",
            dataStoreMock.data.first()[stringPreferencesKey("app_theme")]
                ?: fail("Null value")
        )
    }

    @Test
    fun `backup should add dark theme`() = runTest {
        sut.setTheme(Theme.Dark)

        val result = sut.backup()

        assertNotNull(result.find { it.name == "application.theme" && it.value == "Dark" })
    }

    @Test
    fun `themeFlow should be System by default`() = runTest {
        assertEquals(Theme.System, sut.themeFlow.first())
    }

    @Test
    fun `applyDateOnSelectionFlow should be off by default`() = runTest {
        assertFalse(sut.applyDateOnSelectionFlow.first())
    }

    @Test
    fun `setApplyDateOnSelection should keep the value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setApplyDateOnSelection(value)

            assertEquals(value, sut.applyDateOnSelectionFlow.first())
        }
    }

    @Test
    fun `applyDateOnSelection should be restored from the backup`() = runTest {
        sut.setApplyDateOnSelection(true)
        val backup = sut.backup()
        sut.setApplyDateOnSelection(false)

        sut.restore(backup)

        assertTrue(sut.applyDateOnSelectionFlow.first())
    }

    @Test
    fun `restore should reset applyDateOnSelection when the backup does not have it`() = runTest {
        sut.setApplyDateOnSelection(true)

        sut.restore(emptyList())

        assertFalse(sut.applyDateOnSelectionFlow.first())
    }


    @Test
    fun `listDetailFlow should be on by default`() = runTest {
        assertTrue(sut.listDetailFlow.first())
    }

    @Test
    fun `setListDetail should keep the value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setListDetail(value)

            assertEquals(value, sut.listDetailFlow.first())
        }
    }

    @Test
    fun `listDetail should not be in the backup and should survive a restore`() = runTest {
        sut.setListDetail(false)

        val backup = sut.backup()
        sut.restore(emptyList())

        assertTrue(backup.isEmpty())
        assertFalse(sut.listDetailFlow.first())
    }

    @Test
    fun `whatsNewSeenVersionFlow should be null by default`() = runTest {
        assertEquals(null, sut.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `setWhatsNewSeenVersion should keep the version`() = runTest {
        sut.setWhatsNewSeenVersion("3.12")

        assertEquals("3.12", sut.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `seen What's new version should not be in the backup and should survive a restore`() = runTest {
        sut.setWhatsNewSeenVersion("3.12")

        val backup = sut.backup()
        sut.restore(emptyList())

        assertTrue(backup.none { it.value == "3.12" })
        assertEquals("3.12", sut.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `readyToRestore should set key`() = runTest {
        sut.readyToRestore()

        assertTrue(
            dataStoreMock.data.first()[booleanPreferencesKey(BuildKonfig.APPLICATION_ID + "_needReload")]
                ?: fail("Null value")
        )
    }

    @Test
    fun `isReadyToRestore should be false by default`() = runTest {
        assertFalse(sut.isReadyToRestore())
    }

    @Test
    fun `isReadyToRestore should be true after readyToRestore`() = runTest {
        sut.readyToRestore()

        assertTrue(sut.isReadyToRestore())
    }

    @Test
    fun `isReadyToRestore should be true`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey(BuildKonfig.APPLICATION_ID + "_needReload")] = true
        }

        assertTrue(sut.isReadyToRestore())
    }

    @Test
    fun `restoreDone should remove key`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey(BuildKonfig.APPLICATION_ID + "_needReload")] = true
        }

        sut.restoreDone()

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `accountsOrderFlow should parse uuid list`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        val id3 = Uuid.new()
        dataStoreMock.edit {
            it[stringPreferencesKey("accounts_order")] =
                "${id1.asString()},${id2.asString()},${id3.asString()}"
        }

        assertContentEquals(listOf(id1, id2, id3), sut.accountsOrderFlow.first())
    }

    @Test
    fun `budgetsOrderFlow should parse uuid list`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        val id3 = Uuid.new()
        dataStoreMock.edit {
            it[stringPreferencesKey("budgets_order")] =
                "${id1.asString()},${id2.asString()},${id3.asString()}"
        }

        assertContentEquals(listOf(id1, id2, id3), sut.budgetsOrderFlow.first())
    }

    @Test
    fun `setLastUsedTransferAccountId should remove category`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("last_used_category_id")] = "123"
        }

        sut.setLastUsedTransferAccountId(Uuid.random())

        assertFalse(
            dataStoreMock.data.first().asMap()
                .containsKey(stringPreferencesKey("last_used_category_id"))
        )
    }

    @Test
    fun `setLastUsedTransferAccountId should remove key when value is null`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("last_used_transfer_account_id")] = "123"
        }

        sut.setLastUsedTransferAccountId(null)

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `setLastUsedCategoryId should remove key when value is null`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("last_used_category_id")] = "123"
        }

        sut.setLastUsedCategoryId(null)

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }
}
