package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class RecentOperationsUnitTest {
    private val czk = Uuid.random()
    private val eur = Uuid.random()
    private var minute = 59

    private fun row(amount: Int, currency: Uuid = czk, other: Uuid? = null, id: Uuid = Uuid.random()) = TransactionDetails(
        transaction = Transaction(
            id = id, amount = BigDecimal.fromInt(amount), otherTransactionId = other,
            date = LocalDateTime(2026, 12, 13, 10, minute--)
        ),
        currencyId = currency
    )

    private fun transfer(sent: Int, received: Int, to: Uuid = czk): Pair<TransactionDetails, TransactionDetails> {
        val a = Uuid.random(); val b = Uuid.random()
        return row(-sent, czk, b, a) to row(received, to, a, b)
    }

    @Test
    fun takesLastFive() {
        val rows = List(7) { row(-it - 1) }
        assertEquals(rows.take(5).map { it.transaction.id }, RecentOperations.build(rows).map { it.sent.transaction.id })
    }

    @Test
    fun transferCountsAsOneWithSenderSide() {
        val (out, inc) = transfer(100, 100)
        val rows = listOf(inc, out) + List(5) { row(-1) }
        val ops = RecentOperations.build(rows)
        assertEquals(5, ops.size)
        val t = ops.first() as RecentOperation.Transfer
        assertEquals(out.transaction.id, t.sent.transaction.id)
    }

    @Test
    fun sameCurrencyTransferHasNoReceivedLine() {
        val (out, inc) = transfer(100, 100)
        assertNull((RecentOperations.build(listOf(out, inc)).single() as RecentOperation.Transfer).receivedIfDifferentCurrency)
    }

    @Test
    fun crossCurrencyTransferShowsReceived() {
        val (out, inc) = transfer(2500, 100, eur)
        val t = RecentOperations.build(listOf(out, inc)).single() as RecentOperation.Transfer
        assertEquals(inc.transaction.id, t.receivedIfDifferentCurrency?.transaction?.id)
    }

    @Test
    fun plainOperationIsSingle() {
        val r = row(-50)
        assertEquals(RecentOperation.Single(r), RecentOperations.build(listOf(r)).single())
    }
}
