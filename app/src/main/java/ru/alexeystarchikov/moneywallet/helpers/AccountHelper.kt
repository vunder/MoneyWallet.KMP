package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*

object AccountHelper {
    @Suppress("UNCHECKED_CAST")
    fun <T> getValue(info: String?, name: String?, defaultValue: T): T {
        val valueToken = getValueToken(info, name)
        if (valueToken.isNullOrBlank()) return defaultValue

        return when (defaultValue) {
            is BigDecimal -> {
                BigDecimal.valueOf(valueToken.toDouble()) as T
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
                val stringText = valueToken.toString()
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
        if (info.isNullOrBlank()) return name + "=" + getStringValue(value)
        val tokens = StringTokenizer(info, "&")
        val pairs: MutableList<String?> = ArrayList()
        var added = false
        while (tokens.hasMoreTokens()) {
            val pair = tokens.nextToken()
            val tokenPairs = StringTokenizer(pair, "=")
            if (tokenPairs.hasMoreTokens()) {
                val nameToken = tokenPairs.nextToken()
                if (nameToken.isNullOrBlank()) {
                    continue
                }
                if (nameToken == name && tokenPairs.hasMoreElements()) {
                    added = true
                    if (value != null) pairs.add(name + "=" + getStringValue(value))
                } else {
                    pairs.add(pair)
                }
            }
        }
        if (!added && value != null) pairs.add(name + "=" + getStringValue(value))
        return pairs.joinToString("&")
    }

    private fun getValueToken(info: String?, name: String?): String? {
        if (info.isNullOrBlank()) return null
        val tokens = StringTokenizer(info, "&")
        while (tokens.hasMoreTokens()) {
            val tokenPairs = StringTokenizer(tokens.nextToken(), "=")
            if (tokenPairs.hasMoreTokens()) {
                val nameToken = tokenPairs.nextToken()
                if (nameToken.isNullOrBlank()) {
                    continue
                }
                if (nameToken == name && tokenPairs.hasMoreElements()) {
                    return tokenPairs.nextToken()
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
