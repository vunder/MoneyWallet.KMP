package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable

@Immutable
data class ByteArrayWrapper(private val imageData: ByteArray?) {
    fun hasData() = imageData?.isNotEmpty() == true
    val data: ByteArray
        get() = imageData!!
}
