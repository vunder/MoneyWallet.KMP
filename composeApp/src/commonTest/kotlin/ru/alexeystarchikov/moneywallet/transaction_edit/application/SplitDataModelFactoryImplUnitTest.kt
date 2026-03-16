package ru.alexeystarchikov.moneywallet.transaction_edit.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class SplitDataModelFactoryImplUnitTest {
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var projectDaoMock: ProjectDao
    private lateinit var categoryUiModelFactoryMock: CategoryUiModelFactory
    private lateinit var platformMock: Platform

    private lateinit var sut: SplitDataModelFactoryImpl

    @BeforeTest
    fun setup() {
        categoryDaoMock = mock()
        projectDaoMock = mock()
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { categoryDao } returns categoryDaoMock
            every { projectDao } returns projectDaoMock
        }

        categoryUiModelFactoryMock = mock {
            every { from(any(), any()) } returns CategoryUiModel.Empty
        }

        platformMock = mock {
            every { formatNumber(any(), any()) } returns ""
        }

        sut = SplitDataModelFactoryImpl(databaseMock, categoryUiModelFactoryMock, platformMock)
    }

    @Test
    fun `from ScheduledSplit should have same id`() = runTest {
        val split = ScheduledSplit(id = Uuid.new())

        SplitState.entries.forEach { state ->
            val result = sut.from(split, Currency.UNKNOWN, true, state)
            assertEquals(split.id, result.item.id)
        }
    }

    @Test
    fun `from Split should have same id`() = runTest {
        val split = Split(id = Uuid.new())

        SplitState.entries.forEach { state ->
            val result = sut.from(split, Currency.UNKNOWN, true, state)
            assertEquals(split.id, result.item.id)
        }
    }
}
