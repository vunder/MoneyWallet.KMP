package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Bundle
import androidx.navigation.NavType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime

class NavTypeLocalDateTime : NavType<LocalDateTime>(false) {
    override val name: String
        get() = "LocalDateTime"

    override fun put(bundle: Bundle, key: String, value: LocalDateTime) {
        bundle.putSerializable(key, value)
    }

    @Suppress("DEPRECATION")
    override fun get(bundle: Bundle, key: String): LocalDateTime {
        return bundle[key] as LocalDateTime
    }

    override fun parseValue(value: String): LocalDateTime {
        return Json.decodeFromString(value)
    }

    override fun serializeAsValue(value: LocalDateTime): String {
        return Json.encodeToString(value)
    }
}
