package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.Crypto
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.fail

class SecurityPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var cryptoMock: Crypto

    private lateinit var sut: SecurityPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        cryptoMock = mock()

        sut = SecurityPreferenceAccessorImpl(dataStoreFactoryMock, cryptoMock)
    }

    @Test
    fun `setPasswordProtection should set dataStore value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setPasswordProtection(value)

            assertEquals(
                value,
                dataStoreMock.data.first()[booleanPreferencesKey("password_protection")]
                    ?: fail("Null value")
            )
        }
    }

    @Test
    fun `setPasswordProtection should remove pin when disabling pin`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("password_pin_value")] = "123"
        }

        sut.setPasswordProtection(false)

        assertNull(dataStoreMock.data.first()[stringPreferencesKey("password_pin_value")])
    }

    @Test
    fun `setPasswordPin should set dataStore value from crypto`() = runTest {
        every { cryptoMock.encrypt(any()) } calls { (x: String) -> x.reversed() }
        sut.setPasswordPin("112233")

        assertEquals(
            "332211",
            dataStoreMock.data.first()[stringPreferencesKey("password_pin_value")]
                ?: fail("Null value")
        )
        verify { cryptoMock.encrypt("112233") }
    }

    @Test
    fun `setPasswordPin should remove protection when value is empty`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("password_pin_value")] = "123"
            it[booleanPreferencesKey("password_protection")] = true
        }

        sut.setPasswordPin("")

        assertFalse(
            dataStoreMock.data.first()[booleanPreferencesKey("password_protection")]
                ?: fail("Null value")
        )
        assertNull(dataStoreMock.data.first()[stringPreferencesKey("password_pin_value")])
    }

    @Test
    fun `setUseBiometric should set dataStore value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setUseBiometric(value)

            assertEquals(
                value,
                dataStoreMock.data.first()[booleanPreferencesKey("security_biometrics")]
                    ?: fail("Null value")
            )
        }
    }

    @Test
    fun `useBiometricFlow should be false by default`() = runTest {
        assertFalse(sut.useBiometricFlow.first())
    }

    @Test
    fun `useBiometricFlow should read value from dataStore`() = runTest {
        listOf(true, false).forEach { value ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("security_biometrics")] = value
            }

            assertEquals(value, sut.useBiometricFlow.first())
        }
    }

    @Test
    fun `passwordPinFlow should decrypt value`() = runTest {
        dataStoreMock.edit {
            it[stringPreferencesKey("password_pin_value")] = "123"
        }
        every { cryptoMock.decrypt(any()) } returns ""

        sut.passwordPinFlow.first()

        verify { cryptoMock.decrypt("123") }
    }
}
