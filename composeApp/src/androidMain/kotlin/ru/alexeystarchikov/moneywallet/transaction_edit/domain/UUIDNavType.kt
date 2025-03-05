package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Build
import android.os.Bundle
import androidx.navigation.NavType
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class UUIDNavType : NavType<Uuid?>(true) {
    override val name: String
        get() = "uuid"

    override fun get(bundle: Bundle, key: String): Uuid? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return bundle.getSerializable(key, Uuid::class.java)
        else
            return bundle.getSerializable(key) as? Uuid
    }

    override fun parseValue(value: String): Uuid? {
        return if (value == "null") null else value.toUUID()
    }

    override fun put(bundle: Bundle, key: String, value: Uuid?) {
        bundle.putSerializable(key, value)
    }

    override fun serializeAsValue(value: Uuid?): String {
        return value?.asString() ?: "null"
    }
}