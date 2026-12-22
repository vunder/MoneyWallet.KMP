package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class WorkDaoDbTest {
    private val database = WorkDatabase.createInstance(Room.inMemoryDatabaseBuilder<WorkDatabase>())

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private suspend fun addWork(name: String, day: Int, status: Status) = Work(
        id = Uuid.random(),
        name = name,
        startDate = LocalDateTime(2026, 12, day, 10, 0),
        status = status
    ).also { database.workDao.add(it) }

    @Test
    fun `lastSuccessfulTaskWork skips failed and unfinished works and works of other tasks`() = runTest {
        addWork("backup", 1, Status.Success)
        val expected = addWork("backup", 2, Status.Success)
        addWork("backup", 3, Status.Failure)
        addWork("backup", 4, Status.Unknown)
        addWork("sync", 5, Status.Success)

        assertEquals(expected, database.workDao.lastSuccessfulTaskWork("backup").first())
    }

    @Test
    fun `lastSuccessfulTaskWork is null when no work succeeded`() = runTest {
        addWork("backup", 1, Status.Failure)

        assertNull(database.workDao.lastSuccessfulTaskWork("backup").first())
    }
}
