package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.navigation3.runtime.NavKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.Uuid

@Serializable
sealed interface TransactionEditRoutes : NavKey {
    @Serializable
    data class Editor(
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val transaction: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val duplicate: Boolean = false,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val account: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val qr: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val date: String = currentLocalDateTime().toString(),
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val receiver: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val category: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val project: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val memo: String = "",
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val contact: String = "",
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val amount: String? = null,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val schedule: Boolean = false,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val scheduleRegular: Boolean = false,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val editAndExecute: Boolean = false,
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val tags: String = "",
//        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val shortcutId: String? = null
    ) : TransactionEditRoutes {
        val transactionId: Uuid
            get() = transaction?.toUUID() ?: emptyGuid()

        companion object Companion {
            const val DEEP_LINK_ROUTE = "transaction-edit"
            const val DEEP_LINK_ROUTE_OLD =
                "transaction-edit?transaction={transaction}&duplicate={duplicate}&account={account}&qr={qr}&schedule={schedule}&scheduleRegular={scheduleRegular}&editAndExecute={editAndExecute}&atDate={atDate}&receiver={receiver}&category={category}&project={project}&memo={memo}&contact={contact}&amount={amount}&tags={tags}&shortcutId={shortcutId}"

            fun new() = Editor()

            fun edit(transactionId: Uuid) = Editor(
                transaction = transactionId.asString()
            )

            fun editDeepLink(transactionId: Uuid) = buildString {
                append("mwapp://")
                append(DEEP_LINK_ROUTE)
                append("?transaction=")
                append(transactionId.asString())
            }

            fun duplicate(transactionId: Uuid) = Editor(
                transaction = transactionId.asString(),
                duplicate = true
            )

            fun toAccount(accountId: Uuid) = Editor(
                account = accountId.asString()
            )

            fun scanResult(qr: String) = Editor(
                qr = qr
            )

            fun atDate(date: LocalDate) = Editor(
                date = date.toString()
            )

            fun newSchedule() = Editor(
                schedule = true
            )

            fun editSchedule(id: Uuid) = edit(id).copy(schedule = true)

            fun duplicateSchedule(id: Uuid) = duplicate(id).copy(schedule = true)

            fun scheduleRegular(id: Uuid) = editSchedule(id).copy(scheduleRegular = true)

            fun editAndExecuteSchedule(id: Uuid) = edit(id).copy(editAndExecute = true)

            fun fromShortcutDeepLink(
                shortcutId: String,
                transaction: Transaction,
                tags: List<String?>?
            ) =
                buildString {
                    append("mwapp://")
                    append(DEEP_LINK_ROUTE)
                    append('?')

                    val arguments = mutableListOf<String>()
                    arguments.add("shortcutId=$shortcutId")
                    if (transaction.receiverId != null)
                        arguments.add("receiver=${transaction.receiverId!!.asString()}")
                    if (transaction.categoryId != null)
                        arguments.add("category=${transaction.categoryId!!.asString()}")
                    if (transaction.projectId != null)
                        arguments.add("project=${transaction.projectId!!.asString()}")
                    if (!transaction.memo.isNullOrBlank())
                        arguments.add("memo=${UrlEncoderUtil.encode(transaction.memo ?: "")}")
                    val amount = transaction.amount.convertToString()
                    arguments.add("amount=$amount")
                    arguments.add("account=${transaction.accountId.asString()}")
                    if (!transaction.contact.isNullOrBlank())
                        arguments.add("contact=${UrlEncoderUtil.encode(transaction.contact ?: "")}")
                    if (!tags.isNullOrEmpty()) {
                        arguments.add("tags=${UrlEncoderUtil.encode(tags.joinToString("|"))}")
                    }

                    append(arguments.joinToString("&"))
                }
        }
    }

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
    ) : TransactionEditRoutes {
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
    ) : TransactionEditRoutes {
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
    ) : TransactionEditRoutes {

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
