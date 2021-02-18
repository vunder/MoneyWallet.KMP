package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import com.google.gson.annotations.JsonAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.service.EnumByNameAdapter

@JsonAdapter(EnumByNameAdapter::class)
enum class Validity {
    Unknown,

    /// <summary>
    /// License have not checked yet
    /// </summary>
    NotChecked,

    /// <summary>
    /// License is valid: checked in store, present and valid
    /// </summary>
    Valid,

    /// <summary>
    /// License is invalid: do not present in the store
    /// </summary>
    Invalid,

    /// <summary>
    /// Need to recheck license validity
    /// </summary>
    NeedToRecheck
}
