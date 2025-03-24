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
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataExportPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var platformMock: Platform

    private lateinit var sut: DataExportPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        platformMock = mock()

        sut = DataExportPreferenceAccessorImpl(dataStoreFactoryMock, platformMock)
    }

    @Test
    fun `backup should put exportdecimalseparator`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("export_decimal_separator")] = "!!!"
        }

        val result = sut.backup()

        assertNotNull(result.find { it.name == "application.exportdecimalseparator" && it.value == "!!!" })
    }

    @Test
    fun `backup should not put exportdecimalseparator without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("foo")] = false
        }

        val result = sut.backup()

        assertNull(result.find { it.name == "application.exportdecimalseparator" })
    }

    @Test
    fun `restore should put decimal separator`() = runTest {
        sut.restore(
            listOf(
                Option(
                    name = "application.exportdecimalseparator",
                    value = "rrr"
                )
            )
        )

        assertEquals("rrr", sut.exportDecimalSeparatorFlow.first())
    }

    @Test
    fun `restore should remove decimal separator without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("export_decimal_separator")] = false
        }

        sut.restore(
            listOf(
                Option(
                    name = "foo",
                    value = "string"
                )
            )
        )

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `setExportDecimalSeparator should change decimal separator`() = runTest {
        sut.setExportDecimalSeparator(",")

        assertEquals(",", sut.exportDecimalSeparatorFlow.first())
    }

    @Test
    fun `setExportGroupSeparator should change group separator`() = runTest {
        sut.setExportGroupSeparator("|")

        assertEquals("|", sut.exportGroupSeparatorFlow.first())
    }

    @Test
    fun `setExportDateFormat should change date format`() = runTest {
        sut.setExportDateFormat("a.b.c")

        assertEquals("a.b.c", sut.exportDateFormatFlow.first())
    }

    @Test
    fun `setExportFieldsOrder should change fields order`() = runTest {
        sut.setExportFieldsOrder("1")

        assertEquals("1", sut.exportFieldsOrderFlow.first())
    }

    @Test
    fun `setExportFieldsOrder should remove fields order when value is null`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("export_fields_order")] = "aaa"
        }

        sut.setExportFieldsOrder(null)

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `exportDecimalSeparatorFlow should have platform default value`() = runTest {
        every { platformMock.decimalSeparator } returns "123"

        assertEquals("123", sut.exportDecimalSeparatorFlow.first())
    }

    @Test
    fun `exportDecimalSeparatorFlow should have value from preferences`() = runTest {
        every { platformMock.decimalSeparator } returns "123"
        dataStoreMock.edit {
            it[stringPreferencesKey("export_decimal_separator")] = "qwe"
        }

        assertEquals("qwe", sut.exportDecimalSeparatorFlow.first())
    }

    @Test
    fun `exportGroupSeparatorFlow should have platform default value`() = runTest {
        every { platformMock.groupingSeparator } returns "aaa"

        assertEquals("aaa", sut.exportGroupSeparatorFlow.first())
    }

    @Test
    fun `exportGroupSeparatorFlow should have value from preferences`() = runTest {
        every { platformMock.groupingSeparator } returns "bbb"
        dataStoreMock.edit {
            it[stringPreferencesKey("export_group_separator")] = "ccc"
        }

        assertEquals("ccc", sut.exportGroupSeparatorFlow.first())
    }

    @Test
    fun `exportDateFormatFlow should have platform default value`() = runTest {
        every { platformMock.dateFormat } returns "000"

        assertEquals("000", sut.exportDateFormatFlow.first())
    }

    @Test
    fun `exportDateFormatFlow should have value from preferences`() = runTest {
        every { platformMock.dateFormat } returns "!"
        dataStoreMock.edit {
            it[stringPreferencesKey("export_date_format")] = "2"
        }

        assertEquals("2", sut.exportDateFormatFlow.first())
    }
}