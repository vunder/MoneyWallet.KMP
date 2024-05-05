package ru.alexeystarchikov.moneywallet.accounts.domain

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize
import java.util.UUID

@Immutable
@Parcelize
data class CurrencyUiModel(
    val id: UUID,
    val name: String,
    val code: String,
    val suffix: String
) : Parcelable
