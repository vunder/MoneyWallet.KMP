package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListDetailExperimentAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: ListDetailExperimentAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = ListDetailExperimentAccessorImpl(dataStoreFactoryMock)
    }

    @Test
    fun `setEnabled-false set value`() = runTest {
        sut.setEnabled(false)

        assertFalse(sut.enabledFlow.first())
    }

    @Test
    fun `setEnabled-true set value`() = runTest {
        sut.setEnabled(true)

        assertTrue(sut.enabledFlow.first())
    }

    @Test
    fun `feedback is asked once on the third session of the enabled group`() = runTest {
        sut.setEnabled(true)
        val answers = List(5) { sut.registerSessionAndCheckFeedback() }
        assertEquals(listOf(false, false, true, true, true), answers)

        sut.setFeedbackAsked()

        assertFalse(sut.registerSessionAndCheckFeedback())
    }

    @Test
    fun `feedback is never asked of the disabled group`() = runTest {
        sut.setEnabled(false)
        repeat(5) { assertFalse(sut.registerSessionAndCheckFeedback()) }
    }
}
