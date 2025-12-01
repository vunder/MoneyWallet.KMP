package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.zero
import kotlin.uuid.Uuid

@Serializable
sealed interface TransactionEditRoutes {
    @Serializable
    data class AccountSelect(val id: String?) : TransactionEditRoutes

    @Serializable
    data class CategoryTransactionSelect(val categoryId: String?, val accountId: String?) :
        TransactionEditRoutes

    @Serializable
    data class CategorySplitSelect(val id: String?) : TransactionEditRoutes

    @Serializable
    data class ProjectSelect(val id: String?) : TransactionEditRoutes

    @Serializable
    data class ProjectSplitSelect(val id: String?) : TransactionEditRoutes

    @Serializable
    data class ReceiverSelect(
        val useLocation: Boolean,
        val id: String?
    ) : TransactionEditRoutes

    @Serializable
    data object AddCategory : TransactionEditRoutes

    @Serializable
    data object AddProject : TransactionEditRoutes

    @Serializable
    data object AddReceiver : TransactionEditRoutes

    @Serializable
    data class Amount(
        val amount: String,
        val currencyDigits: Int,
        val isNegative: Boolean
    ) {
        companion object {
            fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = Amount(
                amount = amount.convertToString(),
                currencyDigits = currencyDigits,
                isNegative = isNegative
            )
        }
    }

    @Serializable
    data class AmountSplit(
        val amount: String,
        val currencyDigits: Int,
        val isNegative: Boolean
    ) {
        companion object {
            fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = AmountSplit(
                amount = amount.convertToString(),
                currencyDigits = currencyDigits,
                isNegative = isNegative
            )
        }
    }

    @Serializable
    data class SplitEdit(
        val edit: Boolean,
        val splitId: String?,
        @SerialName("cid")
        val categoryId: String?,
        @SerialName("pid")
        val projectId: String?,
        @SerialName("curId")
        val currencyId: String?,
        @SerialName("a")
        val amount: String,
        @SerialName("m")
        val memo: String
    ) {

        companion object {
            fun new(currencyId: Uuid?, amount: BigDecimal? = null) = SplitEdit(
                edit = false,
                splitId = null,
                categoryId = null,
                projectId = null,
                currencyId = currencyId?.asString(),
                amount = (amount ?: BigDecimal.zero()).convertToString(),
                memo = ""
            )

            fun edit(split: SplitUiModel, currencyId: Uuid?) = SplitEdit(
                edit = true,
                splitId = split.id.asString(),
                categoryId = if (split.category !is CategoryUiModel.Empty) split.category.id.asString() else null,
                projectId = split.project?.id?.asString(),
                currencyId = currencyId?.asString(),
                amount = split.amount.value.convertToString(),
                memo = split.memo
            )

            fun duplicate(split: SplitUiModel, currencyId: Uuid?) = SplitEdit(
                edit = false,
                splitId = split.id.asString(),
                categoryId = if (split.category !is CategoryUiModel.Empty) split.category.id.asString() else null,
                projectId = split.project?.id?.asString(),
                currencyId = currencyId?.asString(),
                amount = split.amount.value.convertToString(),
                memo = split.memo
            )
        }
    }

    @Serializable
    data class CurrencyTransfer(
        val sourceAccountId: String,
        val amount: String,
        val destAccountId: String,
        val result: String? = null
    ) : TransactionEditRoutes

    @Serializable
    data object TransactionImages : TransactionEditRoutes

    @Serializable
    data class TransactionLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
        val isTemporary: Boolean = true
    ) : TransactionEditRoutes
}
