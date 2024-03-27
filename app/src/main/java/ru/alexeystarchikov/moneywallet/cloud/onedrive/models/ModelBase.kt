package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.Serializable

@Serializable
abstract class ModelBase {
    val error: Error? = null
}
