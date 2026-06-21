package ru.alexeystarchikov.moneywallet.preferences.security.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityPreferencesViewModelUnitTest {
    private lateinit var preferenceAccessor: SecurityPreferenceAccessor
    private lateinit var sut: SecurityPreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        preferenceAccessor = mock {
            every { passwordProtectionFlow } returns flowOf(false)
            every { useBiometricFlow } returns flowOf(false)
            every { lockInBackgroundFlow } returns flowOf(true)
            every { passwordPinFlow } returns flowOf("1234")
            everySuspend { setPasswordProtection(any()) } returns Unit
            everySuspend { setUseBiometric(any()) } returns Unit
            everySuspend { setLockInBackground(any()) } returns Unit
            everySuspend { setPasswordPin(any()) } returns Unit
        }

        sut = SecurityPreferencesViewModel(preferenceAccessor)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `passwordProtection should return false by default`() {
        assertFalse(sut.passwordProtection.value)
    }

    @Test
    fun `useBiometric should return false by default`() {
        assertFalse(sut.useBiometric.value)
    }

    @Test
    fun `lockInBackground should return true by default`() {
        assertTrue(sut.lockInBackground.value)
    }

    @Test
    fun `setPasswordProtection should call accessor`() = runTest {
        sut.setPasswordProtection(true).join()

        verifySuspend { preferenceAccessor.setPasswordProtection(true) }
    }

    @Test
    fun `setUseBiometric should call accessor`() = runTest {
        sut.setUseBiometric(true).join()

        verifySuspend { preferenceAccessor.setUseBiometric(true) }
    }

    @Test
    fun `setLockInBackground should call accessor`() = runTest {
        sut.setLockInBackground(false).join()

        verifySuspend { preferenceAccessor.setLockInBackground(false) }
    }

    @Test
    fun `setPin should call accessor`() = runTest {
        sut.setPin("9999").join()

        verifySuspend { preferenceAccessor.setPasswordPin("9999") }
    }

    @Test
    fun `isCorrectPin should return true when pin matches`() = runTest {
        val result = sut.isCorrectPin("1234")

        assertTrue(result)
    }

    @Test
    fun `isCorrectPin should return false when pin does not match`() = runTest {
        val result = sut.isCorrectPin("5555")

        assertFalse(result)
    }
}
