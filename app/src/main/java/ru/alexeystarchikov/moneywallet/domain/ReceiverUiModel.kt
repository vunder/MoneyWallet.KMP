package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
interface ReceiverUiModel {
    val id: UUID
    val name: String

    data class SimpleReceiverUiModel(
        override val id: UUID,
        override val name: String,
    ) : ReceiverUiModel

    data class KmDistancedReceiverUiModel(
        override val id: UUID,
        override val name: String,
        val value: Double
    ) : ReceiverUiModel

    data class MDistancedReceiverUiModel(
        override val id: UUID,
        override val name: String,
        val value: Int
    ) : ReceiverUiModel
}
