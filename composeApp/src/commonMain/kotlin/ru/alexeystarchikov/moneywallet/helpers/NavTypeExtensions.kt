package ru.alexeystarchikov.moneywallet.helpers

import androidx.navigation.NavType
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.write
import kotlinx.serialization.json.Json
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import kotlin.reflect.typeOf

inline fun <reified T> navTypeOf(
    isNullableAllowed: Boolean = false,
    json: Json = Json,
) = object : NavType<T>(isNullableAllowed = isNullableAllowed) {
    override fun get(bundle: SavedState, key: String): T? =
        bundle.read { getStringOrNull(key)?.let { json.decodeFromString(it) } }

    override fun parseValue(value: String): T = json.decodeFromString(UrlEncoderUtil.decode(value))

    override fun serializeAsValue(value: T): String =
        UrlEncoderUtil.encode(json.encodeToString(value))

    override fun put(bundle: SavedState, key: String, value: T) =
        bundle.write { putString(key, json.encodeToString(value)) }
}

inline fun <reified T> typeMapOf(
    isNullableAllowed: Boolean = false,
    json: Json = Json { encodeDefaults = false },
) = typeOf<T>() to navTypeOf<T>(isNullableAllowed, json)
