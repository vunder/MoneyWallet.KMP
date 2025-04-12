package ru.alexeystarchikov.moneywallet.accounts_list_widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.preat.peekaboo.image.picker.toImageBitmap
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.OpenAccountDetailsAction
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel
import ru.alexeystarchikov.moneywallet.models.AccountType

@Composable
fun AccountsContent(
    accounts: List<AccountModel>
) {
    LazyColumn(GlanceModifier.fillMaxWidth()) {
        items(items = accounts) { account ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(
                        actionRunCallback<OpenAccountDetailsAction>(
                            actionParametersOf(OpenAccountDetailsAction.ACCOUNT_ID to account.id)
                        )
                    )
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    modifier = GlanceModifier.size(40.dp),
                    provider = if (account.imageData.isNotEmpty())
                        ImageProvider(
                            Json.decodeFromString<ByteArray>(account.imageData).toImageBitmap()
                                .asAndroidBitmap()
//                            decodeSampledBitmapFromResource(
//                                Json.decodeFromString<ByteArray>(account.imageData),
//                                80,
//                                80
//                            ).asAndroidBitmap()
                        )
                    else
                        ImageProvider(getAccountDrawableResource(account.type)),
                    contentDescription = null,
                    colorFilter =
                        if (account.imageData.isNotEmpty())
                            null
                        else
                            ColorFilter.tint(GlanceTheme.colors.onBackground)
                )

                Spacer(GlanceModifier.size(4.dp))

                Column {
                    Text(
                        text = account.name,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onSurface
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = account.balance,
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = GlanceTheme.colors.onSurface
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun getAccountDrawableResource(type: AccountType): Int {
    return when (type) {
        AccountType.BankAccount -> R.drawable.account_type_bankaccount
        AccountType.Cash -> R.drawable.account_type_cash
        AccountType.Credit -> R.drawable.account_type_bankloan
        AccountType.CreditCard, AccountType.DebitCard -> R.drawable.account_type_card
        AccountType.Investments -> R.drawable.account_type_investments
        AccountType.Loan -> R.drawable.account_type_loan
        AccountType.Deposit -> R.drawable.account_type_bankaccount
        AccountType.Other -> R.drawable.account_type_other

        else -> android.R.color.transparent
    }
}

//@Preview
//@Composable
//private fun PreviewAccountsContent() {
//    GlanceTheme {
//    AccountsContent(
//        listOf(
//            AccountModel(
//                name = "Cash",
//                type = AccountType.Cash,
//                imageData = "",
//                balance = "$123.45"
//            )
//        )
//    )
//    }
//}
