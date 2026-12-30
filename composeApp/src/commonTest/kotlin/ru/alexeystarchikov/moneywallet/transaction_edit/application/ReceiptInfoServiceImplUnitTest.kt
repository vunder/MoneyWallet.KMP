package ru.alexeystarchikov.moneywallet.transaction_edit.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.receipt_error_no_receipt_value
import moneywallet.composeapp.generated.resources.receipt_error_no_receipt_yet
import moneywallet.composeapp.generated.resources.receipt_no_data_message
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.Receipt
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ReceiptInfoServiceImplUnitTest {
    private lateinit var crashLoggerMock: CrashLogger

    @BeforeTest
    fun setup() {
        crashLoggerMock = mock {
            every { logError(any<Throwable>(), any<String>()) } returns Unit
        }
    }

    private fun getClient(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient =
        HttpClient(MockEngine.invoke(handler)) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    allowStructuredMapKeys = true
                    coerceInputValues = true
                    useArrayPolymorphism = true
                    prettyPrint = true
                    encodeDefaults = true
                    allowTrailingComma = true
                })
            }
        }

    @Test
    fun `login should return sessionId`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel("""{"sessionId":"12345"}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.login("", "")

        assertIs<NetworkResult.Success<String>>(result)
        assertEquals("12345", result.data)
    }

    @Test
    fun `login should log and return error when exception`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                throw Exception("Some tests error")
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.login("", "")

        assertIs<NetworkResult.Error>(result)
        verify { crashLoggerMock.logError(any<Throwable>(), "ReceiptInfoServiceImpl.login") }
    }

    @Test
    fun `getTicket should receipt identifier`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel("""{"kind":"","id":"some-id","status":0}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getTicket("", "")

        assertIs<NetworkResult.Success<String>>(result)
        assertEquals("some-id", result.data)
    }

    @Test
    fun `getTicket should return error when status is 3`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel("""{"kind":"","id":"some-id","status":3}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getTicket("", "")

        assertIs<NetworkResult.Error>(result)
        assertEquals(Res.string.receipt_error_no_receipt_yet, result.messageId)
    }

    @Test
    fun `getTicket should log and return error when exception`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                throw Exception("error")
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getTicket("", "")

        assertIs<NetworkResult.Error>(result)
        verify { crashLoggerMock.logError(any<Throwable>(), "ReceiptInfoServiceImpl.getTicket") }
    }

    @Test
    fun `getReceipt should return error when no receipt document and status is 3`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel("""{"status":3}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getReceipt("", "")

        assertIs<NetworkResult.Error>(result)
        assertEquals(Res.string.receipt_no_data_message, result.messageId)
    }

    @Test
    fun `getReceipt should return error when no receipt document`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel("""{"status":0}"""),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getReceipt("", "")

        assertIs<NetworkResult.Error>(result)
        assertEquals(Res.string.receipt_error_no_receipt_value, result.messageId)
    }

    @Test
    fun `getReceipt should log and return error when exception`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                throw Exception("foo")
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getReceipt("", "")

        assertIs<NetworkResult.Error>(result)
        verify { crashLoggerMock.logError(any<Throwable>(), "ReceiptInfoServiceImpl.getReceipt") }
    }

    @Test
    fun `getReceipt should divide values to 100`() = runTest {
        val sut = ReceiptInfoServiceImpl(
            client = getClient { _ ->
                respond(
                    content = ByteReadChannel(
                        """{"status":0,"ticket":{"document":{"receipt":{
                    "operationType": 0,
                    "totalSum": 1710,
                    "cashTotalSum": 112,
                    "ecashTotalSum": 10000,
                    "items": [
                      {"sum":554,"price":10}
                    ],
                    }}}}""".trimMargin()
                    ),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            },
            crashLogger = crashLoggerMock
        )

        val result = sut.getReceipt("", "")

        assertIs<NetworkResult.Success<Receipt>>(result)
        assertEquals(17.1, result.data.totalSum)
        assertEquals(1.12, result.data.cashTotalSum)
        assertEquals(100.0, result.data.ecashTotalSum)
        assertEquals(5.54, result.data.items[0].sum)
        assertEquals(0.1, result.data.items[0].price)
    }

    @Test
    fun `getReceipt should divide values and to 100 and change sign when operationType=1`() =
        runTest {
            val sut = ReceiptInfoServiceImpl(
                client = getClient { _ ->
                    respond(
                        content = ByteReadChannel(
                            """{"status":0,"ticket":{"document":{"receipt":{
                    "operationType": 1,
                    "totalSum": 1710,
                    "cashTotalSum": 112,
                    "ecashTotalSum": 10000,
                    "items": [
                      {"sum":554,"price":10}
                    ],
                    }}}}""".trimMargin()
                        ),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                },
                crashLogger = crashLoggerMock
            )

            val result = sut.getReceipt("", "")

            assertIs<NetworkResult.Success<Receipt>>(result)
            assertEquals(-17.1, result.data.totalSum)
            assertEquals(-1.12, result.data.cashTotalSum)
            assertEquals(-100.0, result.data.ecashTotalSum)
            assertEquals(-5.54, result.data.items[0].sum)
            assertEquals(-0.1, result.data.items[0].price)
        }
}
