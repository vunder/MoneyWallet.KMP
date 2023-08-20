package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.wrapContentWidth
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.getResourceColor
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.systemPrimaryColor
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.math.BigDecimal
import java.util.UUID


class AccountWidget : GlanceAppWidget() {
    internal var database: MoneyWalletDatabase? = null

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val accountId = currentState(key = ACCOUNT_ID_KEY)?.toUUID() ?: emptyGuid()
            GlanceTheme {
                WidgetContent(accountId)
            }
        }
    }

    @Composable
    private fun WidgetContent(accountId: UUID = emptyGuid()) {
        if (database == null || accountId.isEmpty())
            return
        val account = database!!.accountRepo.getWithCurrency(accountId) ?: return

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(LocalContext.current.systemPrimaryColor)))
//                .background(ColorProvider(Color(LocalContext.current.getResourceColor(R.attr.colorPrimary))))
                .padding(horizontal = 8.dp)
                .clickable(
                    actionStartActivity<AccountDetailsActivity>(
                        actionParametersOf(
                            ActionParameters.Key<String>(AccountDetailsActivity.EXTRA_ACCOUNT_ID) to accountId.asString(),
                            ActionParameters.Key<Int>(AccountDetailsActivity.EXTRA_ACCOUNT_TYPE) to account.account.type.value
                        )
                    )
                ).cornerRadius(20.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            val textColor =
                ColorProvider(Color(LocalContext.current.getResourceColor(android.R.attr.textColorPrimary)))
            Image(
                modifier = GlanceModifier.size(64.dp),
                provider = if (account.account.hasImage())
                    ImageProvider(
                        decodeSampledBitmapFromResource(
                            account.account.image!!,
                            100,
                            100
                        )
                    )
                else
                    ImageProvider(account.account.type.getImageResource()),
                contentDescription = null,
                colorFilter =
                if (account.account.hasImage())
                    null
                else
                    ColorFilter.tint(textColor)
            )
            Column(
                modifier = GlanceModifier.wrapContentWidth().padding(start = 8.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.Start
            ) {
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = account.account.name
                )
                Text(
                    style = TextStyle(fontSize = 11.sp),
                    text = LocalContext.current.getString(
                        when (account.account.type) {
                            AccountType.BankAccount -> R.string.account_type_bankaccount
                            AccountType.Cash -> R.string.account_type_cash
                            AccountType.Credit -> R.string.account_type_credit
                            AccountType.CreditCard -> R.string.account_type_creditcard
                            AccountType.DebitCard -> R.string.account_type_debitcard
                            AccountType.Investments -> R.string.account_type_investments
                            AccountType.Loan -> R.string.account_type_loan
                            AccountType.Deposit -> R.string.account_type_deposit
                            AccountType.Other -> R.string.account_type_other
                        }
                    )
                )
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = account.currency.amountToText(
                        account.account.balance ?: BigDecimal.ZERO
                    )
                )
            }

            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.End
            ) {
                Image(
                    modifier = GlanceModifier.size(64.dp).clickable(
                        actionStartActivity<TransactionActivity>(actionParametersOf(ID_KEY to accountId.asString()))
                    ),
                    provider = ImageProvider(R.drawable.ic_add_black_24dp),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(textColor)
                )
            }
        }
    }

    companion object {
        val ACCOUNT_ID_KEY = stringPreferencesKey("ACCOUNT_ID")
        private val ID_KEY = ActionParameters.Key<String>(TransactionActivity.EXTRA_ACCOUNT_ID)
    }
}
