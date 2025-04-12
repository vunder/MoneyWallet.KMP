package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.Uuid

sealed class TransactionEditScreen(val route: String) {
    data object EditorScreen : TransactionEditScreen("transaction-edit") {
        val routeTemplate =
            "$route?transaction={transaction}&duplicate={duplicate}&account={account}&qr={qr}&schedule={schedule}&scheduleRegular={scheduleRegular}&editAndExecute={editAndExecute}&atDate={atDate}&receiver={receiver}&category={category}&project={project}&memo={memo}&contact={contact}&amount={amount}&tags={tags}&shortcutId={shortcutId}"

        fun edit(transactionId: Uuid) = buildString {
            append(route)
            append("?transaction=")
            append(transactionId.asString())
        }

        fun duplicate(transactionId: Uuid) = buildString {
            append(route)
            append("?transaction=")
            append(transactionId.asString())
            append("&duplicate=true")
        }

        fun toAccount(accountId: Uuid) = buildString {
            append(route)
            append("?account=")
            append(accountId.asString())
        }

        fun scanResult(qr: String) = buildString {
            append(route)
            append("?qr=${UrlEncoderUtil.encode(qr)}")
        }

        fun atDate(date: LocalDate) = buildString {
            append(route)
            append("?atDate=")
            append(UrlEncoderUtil.encode(date.toString()))
        }

        fun newSchedule() = buildString {
            append(route)
            append("?schedule=true")
        }

        fun editSchedule(id: Uuid) = buildString {
            append(edit(id))
            append("&schedule=true")
        }

        fun duplicateSchedule(id: Uuid) = buildString {
            append(duplicate(id))
            append("&schedule=true")
        }

        fun scheduleRegular(id: Uuid) = buildString {
            append(editSchedule(id))
            append("&scheduleRegular=true")
        }

        fun editAndExecuteSchedule(id: Uuid) = buildString {
            append(edit(id))
            append("&editAndExecute=true")
        }

        fun fromShortcut(shortcutId: String, transaction: Transaction, tags: List<String?>?) =
            buildString {
                append(route)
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

    data object AccountSelectScreen : TransactionEditScreen("account-select") {
        val routeTemplate = "$route/{account}"

        fun select(id: Uuid) = buildString {
            append(route)
            append('/')
            append(id.asString())
        }
    }

    data object CategoryTransactionSelectScreen :
        TransactionEditScreen("category-select-transaction") {
        val routeTemplate = "$route?category={category}&account={account}"

        fun select(categoryId: Uuid?, accountId: Uuid?) = buildString {
            append(route)
            if (categoryId != null) {
                append("?category=")
                append(categoryId.asString())
            } else if (accountId != null) {
                append("?account=")
                append(accountId.asString())
            }
        }
    }

    data object AddCategoryScreen : TransactionEditScreen("add-category")
    data object CategorySplitSelectScreen : TransactionEditScreen("category-select-split") {
        fun route(id: Uuid?) = buildString {
            append(route)
            if (id != null && id.isNotEmpty()) {
                append("?category=")
                append(id.asString())
            }
        }
    }

    data object ProjectSelectScreen : TransactionEditScreen("project-select") {
        val routeTemplate = "$route?project={project}"

        fun select(id: Uuid?) = buildString {
            append(route)
            if (id != null) {
                append("?project=")
                append(id.asString())
            }
        }
    }

    data object ProjectSplitSelectScreen : TransactionEditScreen("project-select-split") {
        fun route(id: Uuid?) = buildString {
            append(route)
            if (id != null && id.isEmpty()) {
                append("?project=")
                append(id.asString())
            }
        }
    }

    data object AddProjectScreen : TransactionEditScreen("add-project")
    data object ReceiverSelectScreen : TransactionEditScreen("receiver-select") {
        val routeTemplate = "$route/{useLocation}?receiver={receiver}"

        fun select(useLocation: Boolean, id: Uuid?) = buildString {
            append(route)
            append("/$useLocation")
            if (id != null) {
                append("?receiver=")
                append(id.asString())
            }
        }
    }

    data object AddReceiverScreen : TransactionEditScreen("add-receiver")
    data object AmountScreen : TransactionEditScreen("transaction-amount") {
        val routeTemplate = "$route/{amount}/{currencyDigits}/{isNegative}"

        fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = buildString {
            append(route)
            append('/')
            append(UrlEncoderUtil.encode(amount.convertToString()))
            append('/')
            append(currencyDigits)
            append('/')
            append(isNegative)
        }
    }

    data object AmountSplitScreen : TransactionEditScreen("split-amount") {
        val routeTemplate = "$route/{amount}/{currencyDigits}/{isNegative}"

        fun edit(amount: BigDecimal, currencyDigits: Int, isNegative: Boolean) = buildString {
            append(route)
            append('/')
            append(UrlEncoderUtil.encode(amount.convertToString()))
            append('/')
            append(currencyDigits)
            append('/')
            append(isNegative)
        }
    }

    data object SplitEditScreen : TransactionEditScreen("split-edit") {
        fun new(currencyId: Uuid?, amount: BigDecimal? = null) = buildString {
            append(route)
            if (currencyId != null) {
                append("?cur=")
                append(currencyId.asString())
            }
            if (amount != null) {
                if (currencyId != null)
                    append("&")
                else
                    append("?")
                append("a=")
                append(UrlEncoderUtil.encode(amount.convertToString()))
            }
        }

        fun edit(split: SplitUiModel, currencyId: Uuid?) = buildString {
            append(route)
            append("?e=true")
            append("&sid=")
            append(split.id.asString())
            appendParams(split, currencyId)
        }

        fun duplicate(split: SplitUiModel, currencyId: Uuid?) = buildString {
            append(route)
            append("?e=false")
            appendParams(split, currencyId)
        }

        private fun StringBuilder.appendParams(split: SplitUiModel, currencyId: Uuid?) {
            if (split.category !is CategoryUiModel.Empty) {
                append("&cid=")
                append(split.category.id.asString())
            }
            if (split.project != null) {
                append("&pid=")
                append(split.project.id.asString())
            }
            if (currencyId != null) {
                append("&cur=")
                append(currencyId.asString())
            }
            append("&a=")
            append(UrlEncoderUtil.encode(split.amount.value.convertToString()))
            if (split.memo.isNotBlank()) {
                append("&m=")
                append(UrlEncoderUtil.encode(split.memo))
            }
        }
    }

    data object CurrencyTransfer : TransactionEditScreen("currency-transfer") {
        fun transfer(
            sourceAccountId: Uuid,
            amount: BigDecimal,
            destAccountId: Uuid,
            result: BigDecimal? = null
        ) = buildString {
            append(route)
            append('/')
            append(sourceAccountId.asString())
            append('/')
            append(UrlEncoderUtil.encode(amount.convertToString()))
            append('/')
            append(destAccountId.asString())
            if (result != null) {
                append("?result=")
                append(UrlEncoderUtil.encode(result.convertToString()))
            }
        }
    }

    data object TransactionImagesScreen : TransactionEditScreen("transaction-images")

    data object TransactionLocation : TransactionEditScreen("transaction-location") {
        val routeTemplate = "$route?latitude={latitude}&longitude={longitude}&temp={temp}"

        fun select(lat: Double? = null, lon: Double? = null, isTemp: Boolean = true) = buildString {
            append(route)
            if (lat != null && lon != null) {
                append("?latitude=$lat&longitude=$lon&temp=$isTemp")
            }
        }
    }
}