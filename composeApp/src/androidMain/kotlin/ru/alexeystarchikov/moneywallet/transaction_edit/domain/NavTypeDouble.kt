package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Bundle
import androidx.navigation.NavType

class NavTypeDouble: NavType<Double?>(true) {
    override val name: String
        get() = "double?"

    override fun put(bundle: Bundle, key: String, value: Double?) {
        if (value != null)
            bundle.putDouble(key, value)
    }

    @Suppress("DEPRECATION")
    override fun get(bundle: Bundle, key: String): Double? {
        return bundle[key] as Double?
    }

    override fun parseValue(value: String): Double {
        return value.toDouble()
    }
}
