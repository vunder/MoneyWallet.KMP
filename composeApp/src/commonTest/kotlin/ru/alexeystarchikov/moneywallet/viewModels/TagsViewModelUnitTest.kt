package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TagDao
import kotlin.test.BeforeTest
import kotlin.test.Test

class TagsViewModelUnitTest {
    private lateinit var daoMock: TagDao
    private lateinit var sut: TagsViewModel

    @BeforeTest
    fun prepare() {
        daoMock = mock<TagDao> {
            every { allFlow() } returns flowOf(emptyList())
            every { queryAll(any<String>()) } returns flowOf(emptyList())
            every { allTagsFlow } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { tagDao } returns daoMock
        }
        sut = TagsViewModel(databaseMock, mock<CrashLogger>())
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() = runTest {
        sut.tags.firstOrNull()

        verify { daoMock.allFlow() }
    }

    @Test
    fun shouldReturnFilteredEntities() = runTest {
        sut.setQuery("foo")
        sut.tags.firstOrNull()

        verify(VerifyMode.not) { daoMock.allFlow() }
        verify { daoMock.queryAll("foo*") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() = runTest {
        sut.setQuery("foo")
        sut.setQuery("")
        sut.tags.firstOrNull()

        verify { daoMock.allFlow() }
    }
}
