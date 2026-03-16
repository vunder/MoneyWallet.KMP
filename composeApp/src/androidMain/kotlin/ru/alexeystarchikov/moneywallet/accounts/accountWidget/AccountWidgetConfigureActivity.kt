package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.preat.peekaboo.image.picker.toImageBitmap
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.math.max
import kotlin.math.min
import kotlin.uuid.Uuid

class AccountWidgetConfigureActivity : AppCompatActivity() {
    private val database: MoneyWalletDatabase by inject()
    private val appPrefs: ApplicationPreferenceAccessor by inject()
    private val transactionPrefs: TransactionPreferenceAccessor by inject()
    private val platform: Platform by inject()
    private var preserveDecimals = true

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val theme: Theme
        val useDynamicColors: Boolean
        runBlocking {
            theme = appPrefs.themeFlow.first()
            useDynamicColors = appPrefs.useDynamicColorFlow.first()
            preserveDecimals = transactionPrefs.preserveDecimalsFlow.first()
        }

        setContent {
            AppTheme(AppThemeHelper.isDarkTheme(theme), useDynamicColors) {
                Content()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Content() {
        val sourceAccounts by combine(
            database.accountRepo.allWithBalance,
            appPrefs.showClosedAccountsFlow
        )
        { list, showClosed ->
            list.filter { showClosed || it.isOpen }.associateBy { it.id }
        }
            .collectAsState(emptyMap())
        val currencies by database.currencyRepo.observeAll
            .collectAsState(emptyList())
        val sourceCurrencies = remember(currencies) { currencies.associateBy { it.id } }

        val order by appPrefs.accountsOrderFlow.collectAsState(emptyList())
        val accounts = remember(sourceAccounts, sourceCurrencies) {
            val list = sourceAccounts.values.toMutableList()
            if (order.isNotEmpty()) {
                for ((index, id) in order.withIndex()) {
                    list.find { it.id == id }?.let {
                        val newIndex = max(0, min(index, list.size - 1))
                        list.remove(it)
                        list.add(newIndex, it)
                    }
                }
            }
            list
                .filter { sourceCurrencies.containsKey(it.currencyId) }
                .map { it to sourceCurrencies[it.currencyId]!! }
        }

        val checkedState = remember { mutableStateOf<Uuid?>(null) }
        val coroutineScope = rememberCoroutineScope()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.widget_account_title)) },
                    actions = {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val manager =
                                        GlanceAppWidgetManager(this@AccountWidgetConfigureActivity)
                                    val widget = AccountWidget()
                                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                                    updateAppWidgetState(
                                        this@AccountWidgetConfigureActivity, glanceId
                                    ) {
                                        val id = checkedState.value!!
                                        val account = sourceAccounts[id]!!
                                        val currency = sourceCurrencies[account.currencyId]!!
                                        it.saveAccount(account, currency)
                                    }
                                    widget.update(this@AccountWidgetConfigureActivity, glanceId)

                                    val resultValue = Intent()
                                    resultValue.putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        appWidgetId
                                    )
                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                }
                            },
                            enabled = checkedState.value != null
                        ) {
                            Icon(
                                painterResource(R.drawable.baseline_save_24),
                                null
                            )
                        }
                    },
                    colors = topAppBarColorsDefault(),
                    scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
                )
            }
        ) { contentPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                items(items = accounts, key = { it.first.id }) { item ->
                    AccountItem(
                        account = item.first,
                        amountText = item.first.balance.formatWith(
                            platform,
                            item.second,
                            preserveDecimals
                        ),
                        checkedState = checkedState
                    )
                }
            }
        }
    }

    @Composable
    private fun AccountItem(
        account: Account,
        amountText: String,
        checkedState: MutableState<Uuid?>
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
                .clickable { checkedState.value = account.id }
        ) {
            RadioButton(
                selected = checkedState.value == account.id,
                onClick = { checkedState.value = account.id }
            )
            if (account.hasImage())
                Image(
//                    bitmap = decodeSampledBitmapFromResource(
//                        account.image!!,
//                        100,
//                        100
//                    ),
                    bitmap = account.image!!.toImageBitmap(),
                    modifier = Modifier.size(40.dp),
                    contentDescription = null
                )
            else
                DrawableResource(
                    drawableRes = account.type.getImageResource(),
                    modifier = Modifier.size(40.dp)
                )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 8.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = account.name
                )
                Text(
                    text = amountText
                )
            }
        }
    }

    @PreviewLightDark
    @Composable
    private fun PreviewAccountItem() {
        AppTheme(useDarkTheme = isSystemInDarkTheme()) {
            AccountItem(
                account = Account(name = "My account"),
                amountText = "$123.45",
                checkedState = remember { mutableStateOf(null) }
            )
        }
    }
}
