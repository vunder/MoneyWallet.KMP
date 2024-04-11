package ru.alexeystarchikov.moneywallet.accounts_list_widget.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
fun AccountsListWidgetItem(
    account: AccountWithCurrency,
    selected: Boolean,
    onSelectionChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                role = Role.Checkbox,
                onClick = { onSelectionChange(!selected) }
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.size(8.dp))

        Checkbox(
            checked = selected,
            onCheckedChange = null
        )

        Spacer(modifier = Modifier.size(8.dp))

        if (account.account.hasImage()) {
            Image(
                bitmap = decodeSampledBitmapFromResource(
                    account.account.image!!,
                    100,
                    100
                ).asImageBitmap(),
                modifier = Modifier.size(40.dp),
                contentDescription = null
            )
        } else {
            Image(
                painter = painterResource(id = account.account.type.getImageResource()),
                modifier = Modifier.size(40.dp),
                contentDescription = null
            )
        }

        Spacer(modifier = Modifier.size(8.dp))

        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = account.account.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = account.currency.amountToText(account.account.balance ?: BigDecimal.ZERO),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountsListWidgetItem() {
    AppTheme {
        AccountsListWidgetItem(
            account = AccountWithCurrency().apply {
                account = Account(name = "Some account", balance = BigDecimal(436223.23))
                currency = Currency(suffix = "$")
            },
            selected = true,
            onSelectionChange = {}
        )
    }
}
