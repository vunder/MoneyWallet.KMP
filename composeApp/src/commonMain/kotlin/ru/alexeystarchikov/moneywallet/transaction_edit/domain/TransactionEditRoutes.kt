package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import kotlin.uuid.Uuid

@Serializable
sealed interface TransactionEditRoutes {
    @Serializable
    data class ProjectSelect(
        val id: String?
    ) : TransactionEditRoutes

    @Serializable
    data class ProjectSplitSelect(
        val id: String?
    ) : TransactionEditRoutes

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
        val data: DataType
    ) {
        @Serializable
        data class DataType(
            @Serializable(with = BigDecimalArraySerializer::class)
            val amount: BigDecimal,
            val currencyDigits: Int,
            val isNegative: Boolean
        )

        companion object {
            fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = Amount(
                DataType(
                    amount = amount,
                    currencyDigits = currencyDigits,
                    isNegative = isNegative
                )
            )
        }
    }

    @Serializable
    data class AmountSplit(
        val data: DataType
    ) {
        @Serializable
        data class DataType(
            @Serializable(with = BigDecimalArraySerializer::class)
            val amount: BigDecimal,
            val currencyDigits: Int,
            val isNegative: Boolean
        )

        companion object {
            fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = AmountSplit(
                DataType(
                    amount = amount,
                    currencyDigits = currencyDigits,
                    isNegative = isNegative
                )
            )
        }
    }

    @Serializable
    data class SplitEdit(
        val data: DataType
    ) {
        @Serializable
        data class DataType(
            val edit: Boolean,
            @Serializable(with = UuidSerializer::class)
            val splitId: Uuid?,
            @Serializable(with = UuidSerializer::class)
            val categoryId: Uuid?,
            @Serializable(with = UuidSerializer::class)
            val projectId: Uuid?,
            @Serializable(with = UuidSerializer::class)
            val currencyId: Uuid?,
            @Serializable(with = BigDecimalArraySerializer::class)
            val amount: BigDecimal?,
            val memo: String?
        )

        companion object {
            fun new(currencyId: Uuid?, amount: BigDecimal? = null) = SplitEdit(
                DataType(
                    edit = false,
                    splitId = null,
                    categoryId = null,
                    projectId = null,
                    currencyId = currencyId,
                    amount = amount,
                    memo = null
                )
            )

            fun edit(split: SplitUiModel, currencyId: Uuid?) = SplitEdit(
                DataType(
                    edit = true,
                    splitId = split.id,
                    categoryId = if (split.category !is CategoryUiModel.Empty) split.category.id else null,
                    projectId = split.project?.id,
                    currencyId = currencyId,
                    amount = split.amount.value,
                    memo = split.memo.ifBlank { null }
                ))

            fun duplicate(split: SplitUiModel, currencyId: Uuid?) = SplitEdit(
                DataType(
                    edit = false,
                    splitId = split.id,
                    categoryId = if (split.category !is CategoryUiModel.Empty) split.category.id else null,
                    projectId = split.project?.id,
                    currencyId = currencyId,
                    amount = split.amount.value,
                    memo = split.memo
                )
            )
        }
    }

    @Serializable
    data class CurrencyTransfer(
        val data: DataType
    ) : TransactionEditRoutes {
        @Serializable
        data class DataType(
            @Serializable(with = UuidSerializer::class)
            val sourceAccountId: Uuid,
            @Serializable(with = BigDecimalArraySerializer::class)
            val amount: BigDecimal,
            @Serializable(with = UuidSerializer::class)
            val destAccountId: Uuid,
            @Serializable(with = BigDecimalArraySerializer::class)
            val result: BigDecimal? = null
        )
    }

    @Serializable
    data object TransactionImages : TransactionEditRoutes

    @Serializable
    data class TransactionLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
        val isTemporary: Boolean = true
    ) : TransactionEditRoutes
}
