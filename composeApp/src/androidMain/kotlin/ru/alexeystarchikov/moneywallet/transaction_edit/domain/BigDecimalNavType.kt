package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Build
import android.os.Bundle
import androidx.navigation.NavType
import java.math.BigDecimal
import java.math.BigInteger

class BigDecimalNavType : NavType<BigDecimal?>(true) {
    override val name: String
        get() = "BigDecimal"

    override fun get(bundle: Bundle, key: String): BigDecimal? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            bundle.getSerializable(key, BigDecimal::class.java)
        else
            bundle.getSerializable(key) as? BigDecimal
    }

    override fun put(bundle: Bundle, key: String, value: BigDecimal?) {
        bundle.putSerializable(key, value)
    }

    override fun parseValue(value: String): BigDecimal? {
        if (value.isEmpty())
            return null

        val parts = value.split('|')
        if (parts.isEmpty())
            return null
        return BigDecimal(BigInteger(parts[0]), parts[1].toInt())
    }

    override fun serializeAsValue(value: BigDecimal?): String {
        if (value != null)
            return "${value.unscaledValue()}|${value.scale()}"
        return  ""
    }
}