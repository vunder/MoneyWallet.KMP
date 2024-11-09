package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.Date

sealed class ProjectionModel {
    data class ProjectionData(
        val date: LocalDateTime,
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
        val date: String,
        val amount: String,
        val balance: String
    ) : ProjectionModel()
}
