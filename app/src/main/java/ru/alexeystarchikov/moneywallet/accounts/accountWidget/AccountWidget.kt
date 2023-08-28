package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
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
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.wrapContentWidth
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.UUID


class AccountWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode
        get() = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val accountId = currentState(key = ACCOUNT_ID_KEY)?.toUUID() ?: emptyGuid()
            if (accountId.isEmpty())
                return@provideContent

            val accountJson = currentState(key = ACCOUNT) ?: ""
            val account = Json.decodeFromString<AccountModel>(accountJson)
            val accountImageJson = currentState(key = ACCOUNT_IMAGE) ?: ""
            val accountImage = if (accountImageJson.isNotBlank())
                Json.decodeFromString<ByteArray>(accountImageJson)
            else
                null
            val currencyJson = currentState(key = CURRENCY) ?: ""
            val currency = Json.decodeFromString<CurrencyModel>(currencyJson)
            GlanceTheme {
                WidgetContent(
                    Account(
                        id = accountId,
                        name = account.name,
                        type = account.type,
                        balance = BigDecimal(account.balance),
                        image = accountImage
                    ),
                    Currency(
                        suffix = currency.suffix,
                        isPrefix = currency.isPrefix,
                        digits = currency.digits
                    )
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(account: Account, currency: Currency) {
        val size = LocalSize.current
        Log.d("account widget", "$size")

        if (size.width > 250.dp) {
            Log.d("account widget", "wide")
            WideWidget(account, currency)
        } else if (size.width > 200.dp) {
            Log.d("account widget", "medium")
            MediumWidget(account, currency)
        } else {
            Log.d("account widget", "small")
            SmallWidget(account, currency)
        }
    }

    @Composable
    private fun commonWidgetModifier(account: Account) = GlanceModifier
        .fillMaxSize()
//        .background(ColorProvider(Color(LocalContext.current.systemPrimaryColor)))
//        .background(ColorProvider(Color(LocalContext.current.getResourceColor(R.attr.colorPrimaryInverse))))
//        .background(ColorProvider(Color(ColorUtils.setAlphaComponent(GlanceTheme.colors.primaryContainer.getColor(
//            LocalContext.current).value.toInt(), 200))))
//                .background(ColorProvider(Color(LocalContext.current.getResourceColor(R.attr.colorPrimary))))
        .background(
            GlanceTheme.colors.onPrimary.getColor(LocalContext.current).let { color ->
                Color(color.red, color.green, color.blue, 0.5f)
            }
        )
        .padding(6.dp)
        .clickable(
            actionStartActivity<AccountDetailsActivity>(
                actionParametersOf(
                    ActionParameters.Key<String>(AccountDetailsActivity.EXTRA_ACCOUNT_ID) to account.id.asString(),
                    ActionParameters.Key<Int>(AccountDetailsActivity.EXTRA_ACCOUNT_TYPE) to account.type.value
                )
            )
        )

    @Composable
    private fun getTextColor() = //GlanceTheme.colors.background
        GlanceTheme.colors.onBackground
//        ColorProvider(Color(LocalContext.current.getResourceColor(android.R.attr.textColorPrimaryInverse)))

    @Composable
    private fun WidgetText(
        modifier: GlanceModifier = GlanceModifier,
        fontSize: TextUnit,
        text: String,
        maxLines: Int = Int.MAX_VALUE
    ) =
        Text(
            text = text,
            modifier = modifier,
            style = TextStyle(fontSize = fontSize, color = getTextColor()),
            maxLines = maxLines
        )

    @Composable
    private fun SmallWidget(account: Account, currency: Currency) {
        Box(
            modifier = commonWidgetModifier(account),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                WidgetText(
                    modifier = GlanceModifier.padding(top = (-3).dp),
                    fontSize = 10.sp,
                    text = getAccountType(account.type)
                )
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    AccountImage(account, 30)
                    WidgetText(
                        modifier = GlanceModifier.padding(start = 4.dp),
                        fontSize = 14.sp,
                        text = account.name,
                        maxLines = 2
                    )
                }
                WidgetText(
                    modifier = GlanceModifier.padding(top = 2.dp),
                    fontSize = 15.sp,
                    text = currency.amountToText(account.balance ?: BigDecimal.ZERO)
                )
            }
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd
            ) {
                AddTransactionImage(accountId = account.id, size = 20)
            }
        }
    }

    @Composable
    private fun MediumWidget(account: Account, currency: Currency) {
        Box(
            modifier = commonWidgetModifier(account),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    AccountImage(account, 40)
                    Column(
                        modifier = GlanceModifier.padding(start = 4.dp)
                    ) {
                        WidgetText(
                            fontSize = 10.sp,
                            text = getAccountType(account.type)
                        )
                        WidgetText(
                            fontSize = 14.sp,
                            text = account.name
                        )
                    }
                }
                WidgetText(
                    modifier = GlanceModifier.padding(top = 4.dp),
                    fontSize = 16.sp,
                    text = currency.amountToText(account.balance ?: BigDecimal.ZERO)
                )
            }
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd
            ) {
                AddTransactionImage(accountId = account.id, size = 30)
            }
        }
    }

    @Composable
    private fun WideWidget(account: Account, currency: Currency) {
        Box(
            modifier = commonWidgetModifier(account),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                AccountImage(account, 64)
                Column(
                    modifier = GlanceModifier.wrapContentWidth().padding(start = 8.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                    horizontalAlignment = Alignment.Horizontal.Start
                ) {
                    WidgetText(
                        fontSize = 17.sp,
                        text = account.name,
                        maxLines = 1
                    )
                    WidgetText(
                        fontSize = 10.sp,
                        text = getAccountType(account.type)
                    )
                    WidgetText(
                        fontSize = 18.sp,
                        text = currency.amountToText(account.balance ?: BigDecimal.ZERO)
                    )
                }
            }

            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd
            ) {
                AddTransactionImage(accountId = account.id, size = 30)
            }
        }
    }

    @Composable
    private fun AccountImage(account: Account, dpSize: Int) {
        Image(
            modifier = GlanceModifier.size(dpSize.dp),
            provider = if (account.hasImage())
                ImageProvider(
                    decodeSampledBitmapFromResource(
                        account.image!!,
                        dpSize * 2,
                        dpSize * 2
                    )
                )
            else
                ImageProvider(account.type.getImageResource()),
            contentDescription = null,
            colorFilter =
            if (account.hasImage())
                null
            else
                ColorFilter.tint(getTextColor())
        )
    }

    @Composable
    private fun AddTransactionImage(accountId: UUID, size: Int) {
        Image(
            modifier = GlanceModifier
                .size(size.dp)
                .clickable(
                    actionStartActivity<TransactionActivity>(actionParametersOf(ID_KEY to accountId.asString()))
                ),
            provider = ImageProvider(R.drawable.ic_add_black_24dp),
            contentDescription = null,
            colorFilter = ColorFilter.tint(getTextColor())
        )
    }

    @Composable
    private fun getAccountType(type: AccountType) =
        LocalContext.current.getString(
            when (type) {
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

    companion object {
        val ACCOUNT_ID_KEY = stringPreferencesKey("ACCOUNT_ID")
        val ACCOUNT = stringPreferencesKey("ACCOUNT_JSON")
        val ACCOUNT_IMAGE = stringPreferencesKey("ACCOUNT_IMAGE")
        val CURRENCY = stringPreferencesKey("CURRENCY_JSON")
        private val ID_KEY = ActionParameters.Key<String>(TransactionActivity.EXTRA_ACCOUNT_ID)
    }
}
