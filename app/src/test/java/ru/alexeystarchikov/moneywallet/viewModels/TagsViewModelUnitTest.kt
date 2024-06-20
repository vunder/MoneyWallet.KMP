package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao

class TagsViewModelUnitTest {
    private lateinit var daoMock: TagDao
    private lateinit var sut: TagsViewModel

    @BeforeEach
    fun prepare() {
        daoMock = mockk<TagDao> {
            every { observeAll() } returns flowOf(emptyList())
            every { queryAll(any<String>()) } returns flowOf(emptyList())
            every { allTagsFlow } returns flowOf(emptyList())
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns daoMock
        }
        sut = TagsViewModel(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.tags.firstOrNull()
        }
        verify { daoMock.observeAll() }
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.tags.firstOrNull()
        }
        verify(exactly = 0) { daoMock.observeAll() }
        verify { daoMock.queryAll("foo") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.tags.firstOrNull()
        }
        verify { daoMock.observeAll() }
    }
}
