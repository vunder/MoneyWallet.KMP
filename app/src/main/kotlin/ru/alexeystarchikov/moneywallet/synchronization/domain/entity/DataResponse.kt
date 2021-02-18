package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

data class DataResponse<T>(
        val succeed: Boolean,
        val statusCode: String,
        val error: String?,
        val data: T?
)
