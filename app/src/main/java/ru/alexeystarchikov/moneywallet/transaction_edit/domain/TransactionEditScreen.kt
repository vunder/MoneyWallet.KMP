package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.net.Uri
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

sealed class TransactionEditScreen(val route: String) {
    data object EditorScreen : TransactionEditScreen("transaction-edit") {
        val routeTemplate =
            "$route?transaction={transactionId}&duplicate={duplicate}&account={account}&qr={qr}&schedule={schedule}&scheduleRegular={scheduleRegular}&editAndExecute={editAndExecute}&date={date}"

        fun edit(transactionId: UUID) = buildString {
            append(route)
            append("?transaction=")
            append(transactionId.asString())
        }

        fun duplicate(transactionId: UUID) = buildString {
            append(route)
            append("?transaction=")
            append(transactionId.asString())
            append("&duplicate=true")
        }

        fun toAccount(accountId: UUID) = buildString {
            append(route)
            append("?account=")
            append(accountId.asString())
        }

        fun scanResult(qr: String) = buildString {
            append(route)
            append("?qr=${Uri.encode(qr)}")
        }

        fun atDate(date: LocalDateTime) = buildString {
            append(route)
            append("?date=")
            append(Uri.encode(Json.encodeToString(date)))
        }

        fun newSchedule() = buildString {
            append(route)
            append("?schedule=true")
        }

        fun editSchedule(id: UUID) = buildString {
            append(edit(id))
            append("&schedule=true")
        }

        fun duplicateSchedule(id: UUID) = buildString {
            append(duplicate(id))
            append("&schedule=true")
        }

        fun scheduleRegular(id: UUID) = buildString {
            append(editSchedule(id))
            append("&scheduleRegular=true")
        }

        fun editAndExecuteSchedule(id: UUID) = buildString {
            append(edit(id))
            append("&editAndExecute=true")
        }
    }

    data object AccountSelectScreen : TransactionEditScreen("account-select") {
        val routeTemplate = "$route/{account}"

        fun select(id: UUID) = buildString {
            append(route)
            append('/')
            append(id.asString())
        }
    }

    data object CategoryTransactionSelectScreen :
        TransactionEditScreen("category-select-transaction") {
        val routeTemplate = "$route?category={category}&account={account}"

        fun select(categoryId: UUID?, accountId: UUID?) = buildString {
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
        fun route(id: UUID?) = buildString {
            append(route)
            if (id != null && id.isNotEmpty()) {
                append("?category=")
                append(id.asString())
            }
        }
    }

    data object ProjectSelectScreen : TransactionEditScreen("project-select") {
        val routeTemplate = "$route?project={project}"

        fun select(id: UUID?) = buildString {
            append(route)
            if (id != null) {
                append("?project=")
                append(id.asString())
            }
        }
    }

    data object ProjectSplitSelectScreen : TransactionEditScreen("project-select-split") {
        fun route(id: UUID?) = buildString {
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

        fun select(useLocation: Boolean, id: UUID?) = buildString {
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
        val routeTemplate = "$route/{amount}/{currencyId}/{isNegative}"

        fun edit(amount: BigDecimal, currencyId: UUID, isNegative: Boolean) = buildString {
            append(route)
            append('/')
            append(Uri.encode("${amount.unscaledValue()}|${amount.scale()}"))
            append('/')
            append(currencyId.asString())
            append('/')
            append(isNegative)
        }
    }

    data object AmountSplitScreen : TransactionEditScreen("split-amount") {
        val routeTemplate = "$route/{amount}/{currencyId}/{isNegative}"

        fun edit(amount: BigDecimal, currencyId: UUID, isNegative: Boolean) = buildString {
            append(route)
            append('/')
            append(Uri.encode("${amount.unscaledValue()}|${amount.scale()}"))
            append('/')
            append(currencyId.asString())
            append('/')
            append(isNegative)
        }
    }

    data object SplitEditScreen : TransactionEditScreen("split-edit") {
        fun new(currencyId: UUID?, amount: BigDecimal? = null) = buildString {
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
                append(Uri.encode("${amount.unscaledValue()}|${amount.scale()}"))
            }
        }

        fun edit(split: SplitUiModel, currencyId: UUID?) = buildString {
            append(route)
            append("?e=true")
            append("&sid=")
            append(split.id.asString())
            appendParams(split, currencyId)
        }

        fun duplicate(split: SplitUiModel, currencyId: UUID?) = buildString {
            append(route)
            append("?e=false")
            appendParams(split, currencyId)
        }

        private fun StringBuilder.appendParams(split: SplitUiModel, currencyId: UUID?) {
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
            append(Uri.encode("${split.amount.value.unscaledValue()}|${split.amount.value.scale()}"))
            if (split.memo.isNotBlank()) {
                append("&m=")
                append(Uri.encode(split.memo))
            }
        }
    }

    data object CurrencyTransfer : TransactionEditScreen("currency-transfer") {
        fun transfer(
            sourceAccountId: UUID,
            amount: BigDecimal,
            destAccountId: UUID,
            result: BigDecimal? = null
        ) = buildString {
            append(route)
            append('/')
            append(sourceAccountId.asString())
            append('/')
            append(Uri.encode("${amount.unscaledValue()}|${amount.scale()}"))
            append('/')
            append(destAccountId.asString())
            if (result != null) {
                append("?result=")
                append(Uri.encode("${result.unscaledValue()}|${result.scale()}"))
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