package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.Crypto
import ru.alexeystarchikov.moneywallet.models.Option
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class TransactionPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var platformMock: Platform
    private lateinit var cryptoMock: Crypto

    private lateinit var sut: TransactionPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        platformMock = mock()
        cryptoMock = mock()

        sut = TransactionPreferenceAccessorImpl(dataStoreFactoryMock, platformMock, cryptoMock)
    }

    @Test
    fun `backup should put showtransactiontime`() = runTest {
        dataStoreMock = dataStories.find { it.first == "TransactionPreferences" }?.third
            ?: fail("Did not find data store")
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("show_transaction_time")] = boolean
            }

            val result = sut.backup()

            assertEquals(
                string,
                result.find { it.name == "application.showtransactiontime" }?.value
            )
        }
    }

    @Test
    fun `backup should not put transactionautofill without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("foo")] = false
        }

        val result = sut.backup()

        assertNull(result.find { it.name == "application.transactionautofill" })
    }

    @Test
    fun `restore should set value for transaction autofill`() = runTest {
        dataStoreMock = dataStories.find { it.first == "TransactionPreferences" }?.third
            ?: fail("Did not find data store")
        mapOf("true" to true, "false" to false).forEach { (stringValue, booleanValue) ->
            sut.restore(listOf(Option("application.transactionautofill", stringValue)))

            assertEquals(
                booleanValue,
                dataStoreMock.data.first()[booleanPreferencesKey("transaction_auto_fill")]
            )
        }
    }

    @Test
    fun `restore should remove transaction autofill without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("transaction_auto_fill")] = false
        }

        sut.restore(listOf(Option(name = "foo", value = "string")))

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `restore should set value for transaction template fields`() = runTest {
        dataStoreMock = dataStories.find { it.first == "TransactionPreferences" }?.third
            ?: fail("Did not find data store")
        sut.restore(listOf(Option("application.transactiontemplatefields", "17")))

        assertEquals(
            17,
            dataStoreMock.data.first()[intPreferencesKey("transaction_template_fields")]
        )
    }

    @Test
    fun `isRussian should be true for 'ru' language`() = runTest {
        every { platformMock.language } returns "ru"

        assertTrue(sut.isRussian)
    }

    @Test
    fun `isRussian should be true for 'ru' country`() = runTest {
        every { platformMock.country } returns "ru"
        every { platformMock.language } returns "1"

        assertTrue(sut.isRussian)
    }

    @Test
    fun `isRussian should be false`() = runTest {
        every { platformMock.language } returns "1"
        every { platformMock.country } returns "2"

        assertFalse(sut.isRussian)
    }

    @Test
    fun `should restore transaction fields order`() = runTest {
        val builder = StringBuilder(
            "<?xml version=\"1.0\" encoding=\"utf-16\"?>\n" +
                    "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">\n"
        )
        builder.appendLine("<ContainerValue>")
            .appendLine("<Name>FooField</Name>")
            .appendLine("<Value>&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;int&gt;42&lt;/int&gt;</Value>")
            .appendLine("<ValueType>System.Int32</ValueType>")
            .appendLine("</ContainerValue>")
        builder.appendLine("</ArrayOfContainerValue>")

        sut.restore(
            listOf(
                Option(
                    name = "container_transactiobeditfieldsorder",
                    value = builder.toString()
                )
            )
        )

        val dataStore = dataStories.find { it.first == "TransactionFieldsOrder" }?.third
            ?: fail("Could not file transactions data store")
        val d = dataStore.data.first()
        assertEquals(42, d[intPreferencesKey("FooField")])
    }
}