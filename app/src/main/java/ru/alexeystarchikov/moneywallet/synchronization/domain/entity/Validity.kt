package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Validity {
    @SerialName("Unknown")
    Unknown,

    /// <summary>
    /// License have not checked yet
    /// </summary>
    @SerialName("NotChecked")
    NotChecked,

    /// <summary>
    /// License is valid: checked in store, present and valid
    /// </summary>
    @SerialName("Valid")
    Valid,

    /// <summary>
    /// License is invalid: do not present in the store
    /// </summary>
    @SerialName("Invalid")
    Invalid,

    /// <summary>
    /// Need to recheck license validity
    /// </summary>
    @SerialName("NeedToRecheck")
    NeedToRecheck
}
