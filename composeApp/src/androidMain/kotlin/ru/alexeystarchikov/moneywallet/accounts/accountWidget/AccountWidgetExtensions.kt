package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.datastore.preferences.core.MutablePreferences
import com.preat.peekaboo.image.picker.toImageBitmap
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.io.ByteArrayOutputStream
import java.io.IOException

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
        val bitmap = account.image!!.toImageBitmap()
//        val bitmap = decodeSampledBitmapFromResource(
//            account.image!!,
//            200,
//            200
//        )
        val b = bitmap.asAndroidBitmap()
        this[AccountWidget.ACCOUNT_IMAGE] = Json.encodeToString(
            bitmapToPNGByteArray(b)
        )
        b.recycle()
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
