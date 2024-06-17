package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize
import java.util.UUID

@Immutable
@Parcelize
sealed interface TransactionImageData : Parcelable {
    val id: UUID

    @Parcelize
    data class Image(override val id: UUID, val data: ByteArray, val note: String) :
        TransactionImageData

    @Parcelize
    data class Add(
        val data: ByteArray,
        val note: String,
        override val id: UUID = UUID.randomUUID()
    ) : TransactionImageData

    @Parcelize
    data class Remove(override val id: UUID) : TransactionImageData
}