package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import ru.alexeystarchikov.moneywallet.toImmutableList

fun List<AccountUiModel>.toAccountPickerItems(): ImmutableList<AccountPickerItem> =
    map {
        AccountPickerItem(
            id = it.id,
            name = it.name,
            balance = it.balance.text,
            isNegativeBalance = it.balance.isNegative,
            isClosed = !it.isOpen
        )
    }.toImmutableList()
