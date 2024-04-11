package ru.alexeystarchikov.moneywallet.accounts_list_widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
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
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource

@Composable
fun AccountsContent(
    accounts: List<AccountModel>
) {
    LazyColumn(GlanceModifier.fillMaxWidth()) {
        items(items = accounts) { account ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clickable(
                        actionStartActivity<AccountDetailsActivity>(
                            actionParametersOf(
                                ActionParameters.Key<String>(AccountDetailsActivity.EXTRA_ACCOUNT_ID) to account.id,
                                ActionParameters.Key<Int>(AccountDetailsActivity.EXTRA_ACCOUNT_TYPE) to account.type.value
                            )
                        )
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    modifier = GlanceModifier.size(40.dp),
                    provider = if (account.imageData.isNotEmpty())
                        ImageProvider(
                            decodeSampledBitmapFromResource(
                                Json.decodeFromString<ByteArray>(account.imageData),
                                80,
                                80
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

                Spacer(GlanceModifier.size(4.dp))

                Column {
                    Text(
                        text = account.name,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = GlanceTheme.colors.onBackground
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = account.balance,
                        style = TextStyle(
                            fontSize = 13.sp,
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
