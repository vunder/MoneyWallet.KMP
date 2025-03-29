package ru.alexeystarchikov.moneywallet.main_screen.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PinAskViewModelUnitTest {
    private val useBiometricsMock = MutableSharedFlow<Boolean>(1)
    private val passwordProtectionMock = MutableSharedFlow<Boolean>(1)
    private val lockInBackgroundMock = MutableSharedFlow<Boolean>(1)
    private lateinit var preferenceMock: SecurityPreferenceAccessor

    private lateinit var sut: PinAskViewModel

    @BeforeTest
    fun setup() {
        preferenceMock = mock {
            every { useBiometricFlow } returns useBiometricsMock
            every { passwordProtectionFlow } returns passwordProtectionMock
            every { lockInBackgroundFlow } returns lockInBackgroundMock
        }

        sut = PinAskViewModel(preferenceMock)
    }

    @Test
    fun `useBiometrics should have values from preferences`() = runTest {
        listOf(false, true).forEach { value ->
            useBiometricsMock.emit(value)

            assertEquals(value, sut.useBiometrics.first())
        }
    }

    @Test
    fun `lockInBackground should be false when passwordProtectionFlow and lockInBackgroundFlow false`() =
        runTest {
            passwordProtectionMock.emit(false)
            lockInBackgroundMock.emit(false)

            assertFalse(sut.lockInBackground.first())
        }

    @Test
    fun `lockInBackground should be false when passwordProtectionFlow=false and lockInBackgroundFlow=true`() =
        runTest {
            passwordProtectionMock.emit(false)
            lockInBackgroundMock.emit(true)

            assertFalse(sut.lockInBackground.first())
        }

    @Test
    fun `lockInBackground should be false when passwordProtectionFlow=true and lockInBackgroundFlow=false`() =
        runTest {
            passwordProtectionMock.emit(true)
            lockInBackgroundMock.emit(false)

            assertFalse(sut.lockInBackground.first())
        }

    @Test
    fun `lockInBackground should be false when passwordProtectionFlow and lockInBackgroundFlow are true`() =
        runTest {
            passwordProtectionMock.emit(true)
            lockInBackgroundMock.emit(true)

            assertTrue(sut.lockInBackground.first())
        }

    @Test
    fun `isCorrectPin should be true when values are the same`() = runTest {
        every { preferenceMock.passwordPinFlow } returns flowOf("qwerty")

        assertTrue(sut.isCorrectPin("qwerty"))
    }

    @Test
    fun `isCorrectPin should be false when values are not the same`() = runTest {
        every { preferenceMock.passwordPinFlow } returns flowOf("")

        assertFalse(sut.isCorrectPin("qwerty"))
    }
}