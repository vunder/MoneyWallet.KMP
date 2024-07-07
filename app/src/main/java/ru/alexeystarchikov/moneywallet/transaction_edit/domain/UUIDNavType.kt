package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Build
import android.os.Bundle
import androidx.navigation.NavType
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import java.util.UUID

class UUIDNavType : NavType<UUID?>(true) {
    override val name: String
        get() = "uuid"

    override fun get(bundle: Bundle, key: String): UUID? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return bundle.getSerializable(key, UUID::class.java)
        else
            return bundle.getSerializable(key) as? UUID
    }

    override fun parseValue(value: String): UUID? {
        return if (value == "null") null else value.toUUID()
    }

    override fun put(bundle: Bundle, key: String, value: UUID?) {
        bundle.putSerializable(key, value)
    }

    override fun serializeAsValue(value: UUID?): String {
        return value?.asString() ?: "null"
    }
}