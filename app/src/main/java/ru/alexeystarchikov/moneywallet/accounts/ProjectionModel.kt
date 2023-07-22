package ru.alexeystarchikov.moneywallet.accounts

import com.brandongogetap.stickyheaders.exposed.StickyHeader
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.Date

sealed class ProjectionModel {
    data class ProjectionData(
        val date: Date,
        val amount: BigDecimal,
        val currency: Currency,
        val account: String,
        val project: String?,
        val category: String?,
        val receiver: String?,
        val otherAccount: String?,
        val memo: String?
    ) : ProjectionModel()

    data class ProjectionHeader(
        val date: Date,
        val amount: BigDecimal,
        val balance: BigDecimal,
        val currency: Currency
    ) : ProjectionModel(), StickyHeader
}
