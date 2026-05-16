package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
class UserDataInformation(
    val userId: String,
    val hasAnyData: Boolean,
    val hasScope: Boolean
)
