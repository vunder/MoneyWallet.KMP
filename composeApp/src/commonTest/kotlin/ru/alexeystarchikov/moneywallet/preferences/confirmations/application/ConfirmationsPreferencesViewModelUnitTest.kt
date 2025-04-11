package ru.alexeystarchikov.moneywallet.preferences.confirmations.application

import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test

class ConfirmationsPreferencesViewModelUnitTest {
    private lateinit var preferenceAccessorMock: ConfirmationsPreferenceAccessor

    private lateinit var sut: ConfirmationsPreferencesViewModel

    @BeforeTest
    fun setup() {
        preferenceAccessorMock = mock(MockMode.autofill)

        sut = ConfirmationsPreferencesViewModel(preferenceAccessorMock)
    }

    @Test
    fun `setExitConfirmation should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setExitConfirmation(value).join()

            verifySuspend { preferenceAccessorMock.setExitConfirmation(value) }
        }
    }

    @Test
    fun `setScheduledTransactionExecution should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setScheduledTransactionExecution(value).join()

            verifySuspend { preferenceAccessorMock.setScheduledTransactionExecution(value) }
        }
    }

    @Test
    fun `setConfirmChangesCancellation should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setConfirmChangesCancellation(value).join()

            verifySuspend { preferenceAccessorMock.setConfirmChangesCancellation(value) }
        }
    }
}