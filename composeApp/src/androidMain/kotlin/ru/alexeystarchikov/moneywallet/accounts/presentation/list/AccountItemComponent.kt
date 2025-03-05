package ru.alexeystarchikov.moneywallet.accounts.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountListItem
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.CreditCardListItem
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.DebitCardListItem
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.LoanListItem

@Composable
fun AccountItemComponent(
    modifier: Modifier = Modifier,
    item: AccountUiModel,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    when (item) {
        is AccountUiModel.CreditCardAccountUiModel ->
            CreditCardListItem(
                modifier = modifier,
                item = item,
                onClick = onClick,
                onLongClick = onLongClick
            )

        is AccountUiModel.DebitCardAccountUiModel ->
            DebitCardListItem(
                modifier = modifier,
                item = item,
                onClick = onClick,
                onLongClick = onLongClick
            )

        is AccountUiModel.LoanAccountUiModel ->
            LoanListItem(
                modifier = modifier,
                item = item,
                onClick = onClick,
                onLongClick = onLongClick
            )

        else ->
            AccountListItem(
                modifier = modifier,
                item = item,
                onClick = onClick,
                onLongClick = onLongClick
            )
    }
}
