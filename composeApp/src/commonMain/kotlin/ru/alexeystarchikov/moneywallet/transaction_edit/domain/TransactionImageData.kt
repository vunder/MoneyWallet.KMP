package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

@Immutable
@Serializable
sealed interface TransactionImageData {
    val id: Uuid

    @Serializable
    data class Image(override val id: Uuid, val data: ByteArray, val note: String) :
        TransactionImageData

    @Serializable
    data class Add(
        val data: ByteArray,
        val note: String,
        override val id: Uuid = Uuid.new()
    ) : TransactionImageData

    @Serializable
    data class Remove(override val id: Uuid) : TransactionImageData
}