package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun AccountBalanceComponent(balance: AccountBalance) {
    Text(
        text = balance.text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 16.sp,
            color = if (balance.value < BigDecimal.ZERO && balance.value.abs().toDouble() > 1e-6)
                customColors.accountNegativeBalanceColor
            else
                customColors.accountPositiveBalanceColor
        )
    )
}
