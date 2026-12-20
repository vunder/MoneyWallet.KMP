package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation3.runtime.NavKey

/** Same as Navigation 3's internal default content key of a `NavEntry`. */
fun contentKeyOf(key: NavKey): Any = "$key:${key::class}"
