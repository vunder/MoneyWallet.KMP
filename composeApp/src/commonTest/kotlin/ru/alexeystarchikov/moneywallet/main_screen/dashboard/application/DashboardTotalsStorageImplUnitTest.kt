package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.edit
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessorFactory
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DashboardTotalsStorageImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var accessorFactoryMock: DashboardTotalsAccessorFactory
    private lateinit var sut: DashboardTotalsStorageImpl

    @BeforeTest
    fun setup() {
        accessorFactoryMock = mock()

        sut = DashboardTotalsStorageImpl(
            dataStoreFactory = dataStoreFactoryMock,
            dashboardTotalsAccessorFactory = accessorFactoryMock
        )
    }

    @Test
    fun `update should triggers finalizeUpdates`() = runTest {
        val accessorMock = mock<DashboardTotalsAccessor> {
            every { hasChanges } returns false
            every { finalizeUpdates() } returns Unit
        }
        every { accessorFactoryMock.create(any()) } returns accessorMock

        sut.update { }

        verify(VerifyMode.exactly(1)) { accessorMock.finalizeUpdates() }
    }

    @Test
    fun `update should remove CHANGES_KEY when hasChanges=true`() = runTest {
        val accessorMock = mock<DashboardTotalsAccessor> {
            every { hasChanges } returns true
            every { finalizeUpdates() } returns Unit
        }
        every { accessorFactoryMock.create(any()) } returns accessorMock
        dataStoreMock.edit { it[DashboardTotalsAccessor.CHANGES_KEY] = true }

        sut.update { }

        assertFalse(dataStoreMock.data.first().contains(DashboardTotalsAccessor.CHANGES_KEY))
    }

    @Test
    fun `update should not remove CHANGES_KEY when hasChanges=false`() = runTest {
        val accessorMock = mock<DashboardTotalsAccessor> {
            every { hasChanges } returns false
            every { finalizeUpdates() } returns Unit
        }
        every { accessorFactoryMock.create(any()) } returns accessorMock
        dataStoreMock.edit { it[DashboardTotalsAccessor.CHANGES_KEY] = true }

        sut.update { }

        assertTrue(dataStoreMock.data.first().contains(DashboardTotalsAccessor.CHANGES_KEY))
    }

    @Test
    fun `updateIfNeeded should not triggers finalizeUpdates when no TOTAL_KEY`() = runTest {
        val accessorMock = mock<DashboardTotalsAccessor>()
        every { accessorFactoryMock.create(any()) } returns accessorMock

        sut.updateIfNeeded { }

        verify(VerifyMode.not) { accessorMock.finalizeUpdates() }
    }

    @Test
    fun `updateIfNeeded should triggers finalizeUpdates when has TOTAL_KEY`() = runTest {
        val accessorMock = mock<DashboardTotalsAccessor> {
            every { finalizeUpdates() } returns Unit
        }
        every { accessorFactoryMock.create(any()) } returns accessorMock

        dataStoreMock.edit {
            it[DashboardTotalsAccessor.TOTAL_KEY] = ""
        }
        sut.updateIfNeeded { }

        verify(VerifyMode.exactly(1)) { accessorMock.finalizeUpdates() }
    }
}
