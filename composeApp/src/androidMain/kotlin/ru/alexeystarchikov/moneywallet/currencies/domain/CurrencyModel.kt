package ru.alexeystarchikov.moneywallet.currencies.domain

import androidx.compose.runtime.Immutable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Immutable
data class CurrencyModel(
    val id: Uuid,
    val name: String,
    val isoCode: String,
    val suffix: String,
    val isMain: Boolean,
    val rateText: String,
    val dateText: String
)
