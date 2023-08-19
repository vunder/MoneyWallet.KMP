package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.wrapContentWidth
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import java.math.BigDecimal
import java.util.UUID


class AccountWidget() : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val accountId = currentState(key = ACCOUNT_ID_KEY)?.toUUID() ?: emptyGuid()
//            database.accountRepo.getWithCurrency(accountId)
            WidgetContent(accountId)
        }
    }

    @Composable
    private fun WidgetContent(accountId: UUID = emptyGuid()) {
//        val account by database.accountRepo.getWithCurrency(accountId)
//            .collectAsStateWithLifecycle(null)
//        if (account == null)
//            return

        Row(
            modifier = GlanceModifier.fillMaxSize()
        ) {
            Image(
                modifier = GlanceModifier.size(64.dp),
                provider = ImageProvider(R.drawable.account_type_bankaccount),
                contentDescription = null
            )
            Column(
                modifier = GlanceModifier.fillMaxHeight().padding(start = 8.dp),
                verticalAlignment = Alignment.Vertical.Top,
                horizontalAlignment = Alignment.Horizontal.Start
            ) {
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = "account"//account!!.account.name
                )
                Text(
                    style = TextStyle(fontSize = 11.sp),
                    text = accountId.asString()// account!!.account.type.toString()
                )
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = "$0"
                    //account!!.currency.amountToText(
                    //account!!.account.balance ?: BigDecimal.ZERO)
                )
            }

            Column(
                modifier = GlanceModifier.wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.End
            ) {
                Image(
                    modifier = GlanceModifier.size(64.dp),
                    provider = ImageProvider(R.drawable.ic_add_white_24dp),
                    contentDescription = null
                )
            }
        }
    }

    companion object {
        val ACCOUNT_ID_KEY = stringPreferencesKey("ACCOUNT_ID")
    }
}
