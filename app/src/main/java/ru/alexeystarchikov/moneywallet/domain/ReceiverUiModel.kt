package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid

@Immutable
interface ReceiverUiModel {
    val id: Uuid
    val name: String

    data class SimpleReceiverUiModel(
        override val id: Uuid,
        override val name: String,
    ) : ReceiverUiModel

    data class KmDistancedReceiverUiModel(
        override val id: Uuid,
        override val name: String,
        val value: Double
    ) : ReceiverUiModel

    data class MDistancedReceiverUiModel(
        override val id: Uuid,
        override val name: String,
        val value: Int
    ) : ReceiverUiModel
}
