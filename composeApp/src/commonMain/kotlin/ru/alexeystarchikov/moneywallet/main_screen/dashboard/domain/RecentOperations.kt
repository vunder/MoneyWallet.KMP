package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails

/** A Dashboard "Recent operations" row (#80). [sent]: the row's own side (the sender side for a transfer). */
sealed interface RecentOperation {
    val sent: TransactionDetails

    data class Single(override val sent: TransactionDetails) : RecentOperation

    /** Transfer "A → B": [received] is the other side; shown as a second line only when currencies differ. */
    data class Transfer(override val sent: TransactionDetails, val received: TransactionDetails?) : RecentOperation {
        val receivedIfDifferentCurrency: TransactionDetails?
            get() = received?.takeIf { it.currencyId != sent.currencyId }
    }
}

object RecentOperations {
    const val LIMIT = 5

    /** Rows to read: every operation may be a two-row transfer. */
    const val WINDOW = LIMIT * 2

    /** [rows] newest first, including both sides of transfers; a transfer counts as one operation. */
    fun build(rows: List<TransactionDetails>, limit: Int = LIMIT): List<RecentOperation> {
        val byId = rows.associateBy { it.transaction.id }
        val seen = HashSet<kotlin.uuid.Uuid>()
        val result = ArrayList<RecentOperation>(limit)
        for (row in rows) {
            if (result.size == limit) break
            val t = row.transaction
            if (!seen.add(t.id)) continue
            val otherId = t.otherTransactionId
            if (otherId == null) {
                result += RecentOperation.Single(row)
                continue
            }
            seen.add(otherId)
            // sender = negative side; with the partner missing, the row stays as is (title follows its direction)
            val other = byId[otherId]
            result += if (other != null && t.amount > BigDecimal.ZERO) RecentOperation.Transfer(other, row)
            else RecentOperation.Transfer(row, other)
        }
        return result
    }
}
