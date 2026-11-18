package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun AccountBalanceComponent(balance: AccountBalance, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = balance.text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 16.sp,
            color = if (balance.isNegative)
                customColors.accountNegativeBalanceColor
            else
                customColors.accountPositiveBalanceColor
        )
    )
}
