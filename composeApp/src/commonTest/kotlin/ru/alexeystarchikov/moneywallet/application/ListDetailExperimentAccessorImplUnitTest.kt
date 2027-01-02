package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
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
    fun `enabledFlow is on by default`() = runTest {
        assertTrue(sut.enabledFlow.first())
    }
}
