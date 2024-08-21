package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Bundle
import androidx.navigation.NavType
import java.time.LocalDate

class NavTypeLocalDate : NavType<LocalDate?>(true) {
    override val name: String
        get() = "LocalDate"

    override fun put(bundle: Bundle, key: String, value: LocalDate?) {
        if (value != null)
            bundle.putSerializable(key, value)
    }

    @Suppress("DEPRECATION")
    override fun get(bundle: Bundle, key: String): LocalDate? {
        return bundle[key] as LocalDate?
    }

    override fun parseValue(value: String): LocalDate {
        return LocalDate.parse(value)
    }

    override fun serializeAsValue(value: LocalDate?): String {
        return value?.toString() ?: ""
    }
}
