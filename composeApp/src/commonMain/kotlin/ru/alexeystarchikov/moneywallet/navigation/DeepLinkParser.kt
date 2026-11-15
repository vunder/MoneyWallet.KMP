package ru.alexeystarchikov.moneywallet.navigation

import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes

/**
 * Maps an external `mwapp://` URI to the route it opens, or `null` if the URI is not a known deep link.
 *
 * Mirrors the `navDeepLink` patterns declared in the Nav2 graph, so it can replace them once
 * navigation no longer relies on Nav2 deep link matching.
 */
object DeepLinkParser {
    private const val SCHEME = "mwapp://"

    fun parse(uri: String): Any? {
        if (!uri.startsWith(SCHEME)) return null

        return try {
            val rest = uri.removePrefix(SCHEME)
            val segments = rest.substringBefore('?').split('/').map(::decode)
            val query = if ('?' in rest) parseQuery(rest.substringAfter('?')) else emptyMap()
            match(segments, query)
        } catch (_: IllegalArgumentException) {
            // malformed percent-encoding
            null
        }
    }

    private fun match(segments: List<String>, query: Map<String, String>): Any? {
        val argument = segments.getOrNull(1)?.takeIf { segments.size == 2 && it.isNotEmpty() }
        val noArguments = segments.size == 1

        return when (segments.first()) {
            "main" -> argument?.let { MainRoutes.Main(tab = it) }

            "account-details" -> argument?.let { AccountDetailsRoutes.Details(it) }

            "transactions-list" -> argument
                ?.takeIf { type -> ReviewType.entries.any { it.name == type } }
                ?.let { TransactionsRoutes.List(it) }

            "transaction-edit" -> if (noArguments) editor(query) else null

            "report-details" -> argument?.let {
                ReportRoutes.ReportScreen(reportType = it, configName = query["configName"] ?: "")
            }

            "prefs" -> when (argument) {
                "transactions_preferences" -> PrefsRoutes.Transactions(scrollTo = query["scrollTo"])
                "database_preferences" -> PrefsRoutes.Database(
                    scrollTo = query["scrollTo"],
                    notificationId = query["notificationId"]
                )

                "sync_preferences" -> PrefsRoutes.Synchronization(
                    action = query["action"],
                    notificationId = query["notificationId"]
                )

                else -> null
            }

            "backup-sign-in-error" -> if (noArguments) MainRoutes.BackupSignInError else null

            "quota-error" -> if (noArguments) MainRoutes.QuotaError else null

            else -> null
        }
    }

    // Same arguments as Editor.DEEP_LINK_ROUTE_OLD; `date` is left at its default, as with Nav2
    private fun editor(query: Map<String, String>): TransactionEditRoutes.Editor {
        fun flag(name: String) = query[name]?.toBooleanStrictOrNull() ?: false

        return TransactionEditRoutes.Editor(
            transaction = query["transaction"],
            duplicate = flag("duplicate"),
            account = query["account"],
            qr = query["qr"],
            receiver = query["receiver"],
            category = query["category"],
            project = query["project"],
            memo = query["memo"] ?: "",
            contact = query["contact"] ?: "",
            amount = query["amount"],
            schedule = flag("schedule"),
            scheduleRegular = flag("scheduleRegular"),
            editAndExecute = flag("editAndExecute"),
            tags = query["tags"] ?: "",
            shortcutId = query["shortcutId"]
        )
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split('&')
            .filter { it.isNotEmpty() }
            .associate { decode(it.substringBefore('=')) to decode(it.substringAfter('=', "")) }

    private fun decode(value: String) = UrlEncoderUtil.decode(value)
}
