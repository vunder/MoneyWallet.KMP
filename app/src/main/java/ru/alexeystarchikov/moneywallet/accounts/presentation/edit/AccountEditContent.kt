package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@Composable
fun AccountEditContent(
    modifier: Modifier = Modifier,
    type: AccountType,
    onTypeChanged: (AccountType) -> Unit,
    name: String,
    onNameChanged: (String) -> Unit,
    currency: CurrencyUiModel,
    currencies: ImmutableList<CurrencyUiModel>,
    onCurrencyChanged: (CurrencyUiModel) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Image(
            modifier = Modifier.size(100.dp),
            imageVector = Icons.Default.BrokenImage,
            contentDescription = null,
            contentScale = ContentScale.Fit
        )

        Spacer(Modifier.size(8.dp))

        AccountTypeSelector(
            value = type,
            onValueChanged = onTypeChanged
        )

        Spacer(Modifier.size(8.dp))

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChanged,
            label = { Text(stringResource(id = R.string.account_edit_name)) }
        )

        Spacer(Modifier.size(8.dp))

        CurrencySelector(
            modifier = Modifier.fillMaxWidth(),
            value = currency,
            items = currencies,
            onChanged = onCurrencyChanged
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountEditContent() {
    AppTheme {
        AccountEditContent(
            type = AccountType.DebitCard,
            onTypeChanged = {},
            name = "My account",
            onNameChanged = {},
            currency = CurrencyUiModel(UUID.randomUUID(), "US Dollar", "USD", "$"),
            currencies = persistentListOf(),
            onCurrencyChanged = {}
        )
    }
}
