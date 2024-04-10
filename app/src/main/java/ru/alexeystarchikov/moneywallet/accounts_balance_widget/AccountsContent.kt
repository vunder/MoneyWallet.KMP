package ru.alexeystarchikov.moneywallet.accounts_balance_widget

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.Column
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource

@Composable
fun AccountsContent(accounts: List<AccountModel>) {
    LazyColumn {
        items(items = accounts) { account ->
            Row {
                Image(
                    modifier = GlanceModifier.size(10.dp),
                    provider = if (account.imageData.isNotEmpty())
                        ImageProvider(
                            decodeSampledBitmapFromResource(
                                Json.decodeFromString<ByteArray>(account.imageData),
                                20,
                                20
                            )
                        )
                    else
                        ImageProvider(account.type.getImageResource()),
                    contentDescription = null,
                    colorFilter =
                        if (account.imageData.isNotEmpty())
                            null
                        else
                            ColorFilter.tint(GlanceTheme.colors.onBackground)
                )
                Column {
                    Text(
                        text = account.name,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = GlanceTheme.colors.onBackground
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = account.balance,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = GlanceTheme.colors.onBackground
                        ),
                        maxLines = 1
                    )
                }
            }
        }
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
