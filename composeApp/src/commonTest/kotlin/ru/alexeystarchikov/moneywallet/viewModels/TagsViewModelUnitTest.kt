package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.answering.calls
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class TagsViewModelUnitTest {
    private lateinit var daoMock: TagDao
    private lateinit var sut: TagsViewModel

    @BeforeTest
    fun prepare() {
        daoMock = mock<TagDao>(MockMode.autofill) {
            every { allFlow() } returns flowOf(emptyList())
            every { queryAll(any<String>()) } returns flowOf(emptyList())
            every { allTagsFlow } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { tagDao } returns daoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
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

    @Test
    fun `tags should group by first letter and put names starting with non-letter under hash`() = runTest {
        every { daoMock.allFlow() } returns flowOf(
            listOf(Tag(name = "apple"), Tag(name = "Avocado"), Tag(name = "1st"))
        )

        val result = sut.tags.firstOrNull()!!

        assertEquals(listOf("apple"), result.getValue("a").map { it.name })
        assertEquals(listOf("Avocado"), result.getValue("A").map { it.name })
        assertEquals(listOf("1st"), result.getValue("#").map { it.name })
    }

    @Test
    fun `add should add tag with name`() = runTest {
        everySuspend { daoMock.addTag(any()) } returns Unit

        sut.add("food").join()

        verifySuspend { daoMock.addTag(matches { it.name == "food" && it.id.isNotEmpty() }) }
    }

    @Test
    fun `update should update tag with given id and name`() = runTest {
        val id = Uuid.random()
        everySuspend { daoMock.update(any()) } returns Unit

        sut.update(id, "renamed").join()

        verifySuspend { daoMock.update(matches { it.id == id && it.name == "renamed" }) }
    }

    @Test
    fun `delete should delete db tag`() = runTest {
        val dbTag = Tag(name = "db")
        everySuspend { daoMock.get(any<Uuid>()) } returns dbTag
        everySuspend { daoMock.delete(any()) } returns Unit

        sut.delete(Tag(name = "ui")).join()

        verifySuspend { daoMock.delete(dbTag) }
    }

    @Test
    fun `delete should not call dao delete when tag not found`() = runTest {
        everySuspend { daoMock.get(any<Uuid>()) } returns null
        everySuspend { daoMock.delete(any()) } returns Unit

        sut.delete(Tag(name = "ui")).join()

        verifySuspend(VerifyMode.not) { daoMock.delete(any()) }
    }
}
