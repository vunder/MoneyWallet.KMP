package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
sealed interface TransactionImageData : Parcelable {
    val id: Uuid

    @Parcelize
    data class Image(override val id: Uuid, val data: ByteArray, val note: String) :
        TransactionImageData

    @Parcelize
    data class Add(
        val data: ByteArray,
        val note: String,
        override val id: Uuid = Uuid.randomUUID()
    ) : TransactionImageData

    @Parcelize
    data class Remove(override val id: Uuid) : TransactionImageData
}