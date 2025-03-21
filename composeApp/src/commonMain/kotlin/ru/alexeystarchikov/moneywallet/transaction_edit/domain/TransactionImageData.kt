package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.uuid.Uuid

@Immutable
sealed interface TransactionImageData {
    val id: Uuid

    data class Image(override val id: Uuid, val data: ByteArray, val note: String) :
        TransactionImageData

    data class Add(
        val data: ByteArray,
        val note: String,
        override val id: Uuid = Uuid.new()
    ) : TransactionImageData

    data class Remove(override val id: Uuid) : TransactionImageData
}

@OptIn(ExperimentalEncodingApi::class)
fun TransactionImageData.convertToString(): String =
    when (this) {
        is TransactionImageData.Image -> "Image|${id.asString()}|${Base64.encode(data)}|$note"
        is TransactionImageData.Add -> "Add|${id.asString()}|${Base64.encode(data)}|$note"
        is TransactionImageData.Remove -> "Remove|${id.asString()}"
    }

@OptIn(ExperimentalEncodingApi::class)
fun String.toImageData(): TransactionImageData {
    val items = this.split('|')
    return when (items[0]) {
        "Image" -> TransactionImageData.Image(
            id = items[1].toUUID(),
            data = Base64.decode(items[2]),
            note = items[3]
        )

        "Add" -> TransactionImageData.Add(
            id = items[1].toUUID(),
            data = Base64.decode(items[2]),
            note = items[3]
        )

        "Remove" -> TransactionImageData.Remove(id = items[1].toUUID())

        else -> throw NotImplementedError("Unknown image - $this")
    }
}