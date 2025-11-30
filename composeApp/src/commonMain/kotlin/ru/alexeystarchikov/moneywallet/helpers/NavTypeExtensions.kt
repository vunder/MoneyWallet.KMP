package ru.alexeystarchikov.moneywallet.helpers

import androidx.navigation.NavType
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.write
import kotlinx.serialization.json.Json
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

inline fun <reified T> navTypeOf(
    isNullableAllowed: Boolean = false,
    json: Json = Json,
) = object : NavType<T>(isNullableAllowed = isNullableAllowed) {
    override fun get(bundle: SavedState, key: String): T? =
        bundle.read { json.decodeFromString(getString(key)) }

    override fun parseValue(value: String): T = json.decodeFromString(UrlEncoderUtil.decode(value))

    override fun serializeAsValue(value: T): String =
        UrlEncoderUtil.encode(json.encodeToString(value))

    override fun put(bundle: SavedState, key: String, value: T) =
        bundle.write { putString(key, json.encodeToString(value)) }
}

object CustomNavType {
    val CurrencyTransferNavType =
        object :
            NavType<TransactionEditRoutes.CurrencyTransfer.DataType>(isNullableAllowed = false) {
            override fun put(
                bundle: SavedState,
                key: String,
                value: TransactionEditRoutes.CurrencyTransfer.DataType
            ) {
                bundle.write { putString(key, Json.encodeToString(value)) }
            }

            override fun get(
                bundle: SavedState,
                key: String
            ): TransactionEditRoutes.CurrencyTransfer.DataType {
                return Json.decodeFromString(bundle.read { getString(key) })
            }

            override fun parseValue(value: String): TransactionEditRoutes.CurrencyTransfer.DataType {
                return Json.decodeFromString(UrlEncoderUtil.decode(value))
            }

            override fun serializeAsValue(value: TransactionEditRoutes.CurrencyTransfer.DataType): String {
                return UrlEncoderUtil.encode(Json.encodeToString(value))
            }
        }
}
