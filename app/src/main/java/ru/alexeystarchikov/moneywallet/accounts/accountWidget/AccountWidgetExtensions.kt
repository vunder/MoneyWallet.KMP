package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Date
import java.util.UUID

suspend fun Context.updateAllAccountWidgets() {
    val manager = GlanceAppWidgetManager(this)
    val widget = AccountWidget()
    val glanceIds = manager.getGlanceIds(widget.javaClass)
    glanceIds.forEach { glanceId ->
        updateAppWidgetState(this, glanceId) {
            it[longPreferencesKey("date")] = Date().time
        }
    }
    AccountWidget().updateAll(this)
}

suspend fun Context.updateAccountWidgets(accounts: List<AccountWithCurrency>) {
    Log.d("account widget", "updateAll")
    val manager = GlanceAppWidgetManager(this)
    val widget = AccountWidget()
    val glanceIds = manager.getGlanceIds(widget.javaClass)
    glanceIds.forEach { glanceId ->
        val id = widget.getAppWidgetState<Preferences>(
            this,
            glanceId
        )[AccountWidget.ACCOUNT_ID_KEY]?.toUUID() ?: emptyGuid()
        if (id.isNotEmpty())
            accounts.firstOrNull { it.account.id == id }?.let { data ->
                updateAppWidgetState(this, glanceId) {
                    it.saveAccount(data.account, data.currency)
                    //                it[longPreferencesKey("date")] = Date().time
                }
                widget.update(this, glanceId)
            }
    }
}

suspend fun Context.updateAccountWidget(account: Account, currency: Currency) {
    Log.d("account widget", "updateAll")
    val manager = GlanceAppWidgetManager(this)
    val widget = AccountWidget()
    val glanceIds = manager.getGlanceIds(widget.javaClass)
    glanceIds.forEach { glanceId ->
        val id = widget.getAppWidgetState<Preferences>(
            this,
            glanceId
        )[AccountWidget.ACCOUNT_ID_KEY]?.toUUID() ?: emptyGuid()
        if (id.isNotEmpty() && account.id == id) {
            updateAppWidgetState(this, glanceId) {
                it.saveAccount(account, currency)
//                it[longPreferencesKey("date")] = Date().time
            }
            widget.update(this, glanceId)
        }
    }
}

fun MutablePreferences.saveAccount(account: Account, currency: Currency) {
    this[AccountWidget.ACCOUNT_ID_KEY] =
        account.id.asString()
    this[AccountWidget.ACCOUNT] = Json.encodeToString(
        AccountModel(
            name = account.name,
            type = account.type,
            balance = account.balance!!.toDouble()
        )
    )
    if (account.hasImage()) {
        val bitmap = decodeSampledBitmapFromResource(
            account.image!!,
            200,
            200
        )
        this[AccountWidget.ACCOUNT_IMAGE] = Json.encodeToString(
            bitmapToPNGByteArray(bitmap)
        )
        bitmap.recycle()
    } else {
        this.remove(AccountWidget.ACCOUNT_IMAGE)
    }
    this[AccountWidget.CURRENCY] = Json.encodeToString(
        CurrencyModel(
            suffix = currency.suffix!!,
            isPrefix = currency.isPrefix,
            digits = currency.digits
        )
    )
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
