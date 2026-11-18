package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListDetailExperimentAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private var coin = true
    private lateinit var sut: ListDetailExperimentAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = ListDetailExperimentAccessorImpl(dataStoreFactoryMock) { coin }
    }

    @Test
    fun `enabledFlow assigns a random group once and keeps it`() = runTest {
        coin = false
        assertFalse(sut.enabledFlow.first())

        coin = true
        assertFalse(sut.enabledFlow.first())
    }

    @Test
    fun `setEnabled overrides the assigned group`() = runTest {
        coin = false
        sut.setEnabled(true)

        assertTrue(sut.enabledFlow.first())
    }

    @Test
    fun `feedback is asked once on the third session of the enabled group`() = runTest {
        coin = true
        val answers = List(5) { sut.registerSessionAndCheckFeedback() }
        assertEquals(listOf(false, false, true, true, true), answers)

        sut.setFeedbackAsked()

        assertFalse(sut.registerSessionAndCheckFeedback())
    }

    @Test
    fun `feedback is never asked of the disabled group`() = runTest {
        coin = false
        repeat(5) { assertFalse(sut.registerSessionAndCheckFeedback()) }
    }
}
