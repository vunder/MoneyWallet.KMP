package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.systemPrimaryColor
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class AccountWidgetConfigureActivity : AppCompatActivity() {
    @Inject
    lateinit var database: MoneyWalletDatabase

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

        setContent {
            Content()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Preview
    @Composable
    private fun Content() {
        val sourceAccounts by database.accountRepo.allWithCurrencyAndBalance.collectAsStateWithLifecycle(
            emptyList()
        )
        val accounts = sourceAccounts.toMutableList()
        val orderString = PreferencesHelper.getAccountsOrder(LocalContext.current)
        if (orderString.isNotEmpty()) {
            val order = orderString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
            for ((index, id) in order.withIndex()) {
                accounts.find { it.account.id == id }?.let {
                    accounts.remove(it)
                    val newIndex = max(0, min(index, accounts.size - 1))
                    accounts.add(newIndex, it)
                }
            }
        }
        val checkedState = remember { mutableStateOf<AccountWithCurrency?>(null) }
        val coroutineScope = rememberCoroutineScope()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(LocalContext.current.getString(R.string.widget_account_title)) },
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
                                        val data = checkedState.value!!
                                        it[AccountWidget.ACCOUNT_ID_KEY] =
                                            data.account.id.asString()
                                        it[AccountWidget.ACCOUNT] = Json.encodeToString(
                                            AccountModel(
                                                name = data.account.name,
                                                type = data.account.type,
                                                balance = data.account.balance!!.toDouble()
                                            )
                                        )
                                        if (data.account.hasImage()) {
                                            val bitmap = decodeSampledBitmapFromResource(
                                                data.account.image!!,
                                                200,
                                                200
                                            )
                                            it[AccountWidget.ACCOUNT_IMAGE] = Json.encodeToString(
                                                bitmapToPNGByteArray(bitmap)
                                            )
                                            bitmap.recycle()
                                        }
                                        it[AccountWidget.CURRENCY] = Json.encodeToString(
                                            CurrencyModel(
                                                suffix = data.currency.suffix!!,
                                                isPrefix = data.currency.isPrefix,
                                                digits = data.currency.digits
                                            )
                                        )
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
                                painter = painterResource(id = R.drawable.ic_save_black_24dp),
                                contentDescription = null
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(LocalContext.current.systemPrimaryColor)),
                    scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
                )
            }
        ) { contentPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                items(accounts) { item ->
                    AccountItem(item, checkedState)
                }
            }
        }
    }

    @Preview(heightDp = 50)
    @Composable
    private fun AccountItem(
        data: AccountWithCurrency = AccountWithCurrency().apply {
            account = Account(name = "My account")
            currency = Currency(suffix = "$")
        },
        checkedState: MutableState<AccountWithCurrency?> = mutableStateOf(null)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
                .clickable { checkedState.value = data }
        ) {
            RadioButton(
                selected = checkedState.value == data,
                onClick = { checkedState.value = data }
            )
            if (data.account.hasImage())
                Image(
                    bitmap = decodeSampledBitmapFromResource(
                        data.account.image!!,
                        100,
                        100
                    ).asImageBitmap(),
                    modifier = Modifier.size(40.dp),
                    contentDescription = null
                )
            else
                Image(
                    painter = painterResource(id = data.account.type.getImageResource()),
                    modifier = Modifier.size(40.dp),
                    contentDescription = null
                )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 8.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = data.account.name
                )
                Text(
                    text = data.currency.amountToText(data.account.balance ?: BigDecimal.ZERO)
                )
            }
        }
    }

    private fun doResize(bitmap: Bitmap): ByteArray {
        var bytes: ByteArray?
        var scale = max(1f, bitmap.byteCount / 2_000_000f)
        do {
            //Reducing by 10% until we'd fix image size limit
            val reducedBitmap = reduceSize(bitmap, scale)
            bytes = bitmapToPNGByteArray(reducedBitmap)
            reducedBitmap.recycle()
            scale *= 0.9f
        } while (bytes!!.size > 2_000_000)
        bitmap.recycle()
        return bytes
    }

    private fun reduceSize(bitmap: Bitmap, scale: Float): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        // CREATE A MATRIX FOR THE MANIPULATION
        val matrix = Matrix()
        // RESIZE THE BIT MAP
        matrix.postScale(scale, scale)

        // "RECREATE" THE NEW BITMAP
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, false)
    }

    private fun bitmapToPNGByteArray(bitmap: Bitmap): ByteArray? {
        return try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val bytes = stream.toByteArray()
            stream.close()
            bytes
        } catch (e: IOException) {
            CrashesHelper.logError(e, "AccountWidgetConfigureActivity.bitmapToJPEGByteArray")
            null
        }
    }
}
