package ru.alexeystarchikov.moneywallet.main_screen

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.app_name
import moneywallet.composeapp.generated.resources.title_accounts
import moneywallet.composeapp.generated.resources.title_budgets
import moneywallet.composeapp.generated.resources.title_review
import moneywallet.composeapp.generated.resources.title_schedule
import org.jetbrains.compose.resources.StringResource

/** Toolbar title of the main screen tab, same as the tab label */
internal fun mainTabTitle(page: Int): StringResource = when (page) {
    0 -> Res.string.title_review
    1 -> Res.string.title_accounts
    2 -> Res.string.title_schedule
    3 -> Res.string.title_budgets
    else -> Res.string.app_name
}
