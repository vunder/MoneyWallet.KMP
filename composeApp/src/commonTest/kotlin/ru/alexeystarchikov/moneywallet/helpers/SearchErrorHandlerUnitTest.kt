package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.CrashLogger
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeCrashLogger : CrashLogger {
    val loggedSources = mutableListOf<String>()

    override fun d(source: String, message: String, props: Map<String, String>?) {}

    override fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
        properties["Source"]?.let { loggedSources.add(it) }
    }

    override suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    ) {
    }
}

class SearchErrorHandlerUnitTest {

    private fun failingFlow(): Flow<List<String>> = flow {
        throw RuntimeException("boom")
    }

    private fun succeedingFlow(value: List<String>): Flow<List<String>> = flow {
        emit(value)
    }

    @Test
    fun `single failure logs the error, posts one snackbar, and emits the fallback`() = runTest {
        val crashLogger = FakeCrashLogger()
        val snackbars = mutableListOf<String>()
        val handler = SearchErrorHandler(crashLogger, "TestSource") { snackbars.add(it) }

        val result = with(handler) { failingFlow().catchSearchErrors(emptyList()) }.toList()

        assertEquals(listOf(emptyList<String>()), result)
        assertEquals(listOf("TestSource"), crashLogger.loggedSources)
        assertEquals(1, snackbars.size)
    }

    @Test
    fun `repeated consecutive failures log each error but post only one snackbar`() = runTest {
        val crashLogger = FakeCrashLogger()
        val snackbars = mutableListOf<String>()
        val handler = SearchErrorHandler(crashLogger, "TestSource") { snackbars.add(it) }

        with(handler) { failingFlow().catchSearchErrors(emptyList()) }.toList()
        with(handler) { failingFlow().catchSearchErrors(emptyList()) }.toList()

        assertEquals(2, crashLogger.loggedSources.size)
        assertEquals(1, snackbars.size)
    }

    @Test
    fun `a successful emission between failures allows the snackbar to fire again`() = runTest {
        val crashLogger = FakeCrashLogger()
        val snackbars = mutableListOf<String>()
        val handler = SearchErrorHandler(crashLogger, "TestSource") { snackbars.add(it) }

        with(handler) { failingFlow().catchSearchErrors(emptyList()) }.toList()
        with(handler) { succeedingFlow(listOf("ok")).catchSearchErrors(emptyList()) }.toList()
        with(handler) { failingFlow().catchSearchErrors(emptyList()) }.toList()

        assertEquals(2, snackbars.size)
    }

    @Test
    fun `a successful flow passes through unaffected`() = runTest {
        val crashLogger = FakeCrashLogger()
        val snackbars = mutableListOf<String>()
        val handler = SearchErrorHandler(crashLogger, "TestSource") { snackbars.add(it) }

        val result =
            with(handler) { succeedingFlow(listOf("a", "b")).catchSearchErrors(emptyList()) }
                .toList()

        assertEquals(listOf(listOf("a", "b")), result)
        assertEquals(0, crashLogger.loggedSources.size)
        assertEquals(0, snackbars.size)
    }
}
