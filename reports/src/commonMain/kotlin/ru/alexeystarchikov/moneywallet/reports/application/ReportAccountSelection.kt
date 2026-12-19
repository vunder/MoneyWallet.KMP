package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import kotlin.uuid.Uuid

private const val SEVERAL_ACCOUNTS_DEFAULT_COUNT = 3

/**
 * Account ids selected in a report: the saved selection, or the default for [settings] when nothing
 * is saved. Empty when the default has no accounts to offer.
 */
fun getReportAccountSelection(
    savedIds: List<Uuid>?,
    allAccounts: List<Account>,
    settings: ReportSettings
): List<Uuid> = savedIds
    ?: when (settings) {
        ReportSettings.SeveralAccounts ->
            allAccounts.filter { it.isOpen }.take(SEVERAL_ACCOUNTS_DEFAULT_COUNT).map { it.id }

        else -> allAccounts.map { it.id }
    }

/**
 * What to save for the picker's [selection], where null means all accounts.
 * [ReportSettings.SeveralAccounts] needs the explicit list: null saved there means its default.
 */
fun getReportAccountsToSave(
    selection: List<Uuid>?,
    allAccounts: List<Account>,
    settings: ReportSettings
): List<Uuid>? =
    if (selection == null && settings == ReportSettings.SeveralAccounts)
        allAccounts.map { it.id }
    else
        selection
