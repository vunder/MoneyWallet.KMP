package ru.alexeystarchikov.moneywallet.helpers

import android.text.TextUtils
import java.util.*

object MapHelper {
    @JvmStatic
    fun unpack(value: String?): Map<String, String> {
        val map: MutableMap<String, String> = LinkedHashMap()
        val tokens = StringTokenizer(value, "&")
        while (tokens.hasMoreTokens()) {
            val pair = tokens.nextToken()
            val tokenPairs = StringTokenizer(pair, "=")
            if (tokenPairs.hasMoreTokens()) {
                val nameToken = tokenPairs.nextToken()
                if (nameToken.isNullOrEmpty()) {
                    continue
                }
                if (tokenPairs.hasMoreTokens()) {
                    map[nameToken] = tokenPairs.nextToken()
                }
            }
        }
        return map
    }

    @JvmStatic
    fun <KT, VT> pack(map: Map<KT, VT>): String {
        val pairs: MutableList<String?> = ArrayList()
        for (key in map.keys) {
            val value = map[key]
            pairs.add(key.toString() + "=" + (value?.toString() ?: ""))
        }
        return TextUtils.join("&", pairs)
    }
}