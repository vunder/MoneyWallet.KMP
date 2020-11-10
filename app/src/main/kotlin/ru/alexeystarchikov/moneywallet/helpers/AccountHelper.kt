package ru.alexeystarchikov.moneywallet.helpers

import android.text.TextUtils
import java.math.BigDecimal
import java.util.*

object AccountHelper {
    @Suppress("UNCHECKED_CAST")
    fun <T> getValue(info: String, name: String, defaultValue: T): T? {
        val valueToken = getValueToken(info, name)
        if (valueToken.isNullOrBlank()) return defaultValue

        return when (defaultValue) {
            is BigDecimal -> {
                BigDecimal.valueOf(valueToken.toDouble()) as T
            }
            is Double -> {
                valueToken.toDouble() as T
            }
            is String -> {
                valueToken as T?
            }
            else -> defaultValue
        }
    }

    fun <T> setValue(info: String?, name: String, value: T?): String {
        if (info.isNullOrBlank()) return name + "=" + getStringValue(value)
        val tokens = StringTokenizer(info, "&")
        val pairs: MutableList<String?> = ArrayList()
        while (tokens.hasMoreTokens()) {
            val pair = tokens.nextToken()
            val tokenPairs = StringTokenizer(pair, "=")
            if (tokenPairs.hasMoreTokens()) {
                val nameToken = tokenPairs.nextToken()
                if (nameToken.isNullOrBlank()) {
                    continue
                }
                if (nameToken.compareTo(name) == 0 && tokenPairs.hasMoreElements()) {
                    if (value != null) pairs.add(name + "=" + getStringValue(value))
                } else {
                    pairs.add(pair)
                }
            }
        }
        return TextUtils.join("&", pairs)
    }

    private fun getValueToken(info: String, name: String): String? {
        if (info.isBlank()) return null
        val tokens = StringTokenizer(info, "&")
        while (tokens.hasMoreTokens()) {
            val tokenPairs = StringTokenizer(tokens.nextToken(), "=")
            if (tokenPairs.hasMoreTokens()) {
                val nameToken = tokenPairs.nextToken()
                if (nameToken.isNullOrBlank()) {
                    continue
                }
                if (nameToken.compareTo(name) == 0 && tokenPairs.hasMoreElements()) {
                    return tokenPairs.nextToken()
                }
            }
        }
        return null
    }

    private fun <T> getStringValue(value: T?): String {
        if (value is BigDecimal) {
            return java.lang.Double.toString((value as BigDecimal).toDouble())
        } else if (value is String) {
            return value
        }
        return value.toString()
    }
}
