package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
class DataResponse<T>(
        val succeed: Boolean,
        val statusCode: String,
        val error: String?,
        val data: T?
)
