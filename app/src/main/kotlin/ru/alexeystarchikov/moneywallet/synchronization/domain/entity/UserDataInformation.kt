package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class UserDataInformation(
        val userId: String,
        val data: DataInformation
)
