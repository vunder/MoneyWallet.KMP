package ru.alexeystarchikov.moneywallet.projection.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency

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
        val memo: String?,
        val tags: List<String> = emptyList(),
        val isTransfer: Boolean = false,
        val otherAccountType: AccountType? = null
    ) : ProjectionModel()

    data class ProjectionHeader(
        val date: String,
        val amount: String,
        val budgetAmount: String,
        val budgetContributions: List<ProjectionBudgetContribution>,
        val balance: String
    ) : ProjectionModel()
}
