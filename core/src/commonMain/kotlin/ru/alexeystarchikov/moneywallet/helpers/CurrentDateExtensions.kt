package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

fun currentLocalDateTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

fun currentUtcDateTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZone.UTC)
