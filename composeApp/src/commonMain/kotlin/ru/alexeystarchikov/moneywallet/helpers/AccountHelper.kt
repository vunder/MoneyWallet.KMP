package ru.alexeystarchikov.moneywallet.helpers

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter

object AccountHelper {
    @Suppress("UNCHECKED_CAST")
    fun <T> getValue(info: String?, name: String?, defaultValue: T): T {
        val valueToken = getValueToken(info, name)
        if (valueToken.isNullOrBlank()) return defaultValue

        return when (defaultValue) {
            is BigDecimal -> {
                BigDecimal.fromDouble(
                    valueToken.toDouble(),
                    BigDecimalTypeConverter.DECIMAL_MODE
                ) as T
            }

            is Float -> {
                valueToken.toFloat() as T
            }

            is Double -> {
                valueToken.toDouble() as T
            }

            is Int -> {
                valueToken.toInt() as T
            }

            is String -> {
                valueToken as T
            }

            is LocalDateTime? -> {
                val stringText = valueToken
                    .replace("%20", " ")
                    .replace("%3A", ":")
                    .replace('T', ' ')
                    .replace("Z", "")
                DateTypeConverter.toDate(stringText) as T
            }

            else -> defaultValue
        }
    }

    fun <T> setValue(info: String?, name: String?, value: T?): String {
        if (info.isNullOrBlank())
            return name + "=" + getStringValue(value)
        val tokens = info.split('&')
        val pairs: MutableList<String?> = ArrayList()
        var added = false
        tokens.forEach { pair ->
            val tokenPairs = pair.split('=')
            if (tokenPairs.isNotEmpty()) {
                val nameToken = tokenPairs[0]
                if (nameToken.isNotBlank()) {
                    if (nameToken == name && tokenPairs.size > 1) {
                        added = true
                        if (value != null) pairs.add(name + "=" + getStringValue(value))
                    } else {
                        pairs.add(pair)
                    }
                }
            }
        }
        if (!added && value != null)
            pairs.add(name + "=" + getStringValue(value))
        return pairs.joinToString("&")
    }

    private fun getValueToken(info: String?, name: String?): String? {
        if (info.isNullOrBlank()) return null
        val tokens = info.split('&')
        tokens.forEach { pair ->
            val tokenPairs = pair.split('=')
            if (tokenPairs.isNotEmpty()) {
                val nameToken = tokenPairs[0]
                if (nameToken.isNotBlank()) {
                    if (nameToken == name && tokenPairs.size > 1) {
                        return tokenPairs[1]
                    }
                }
            }
        }
        return null
    }

    private fun <T> getStringValue(value: T?): String =
        when (value) {
            is BigDecimal -> value.toDouble().toString()
            is LocalDateTime -> DateTypeConverter.toString(value)
            is String -> value
            else -> value.toString()
        }
}
