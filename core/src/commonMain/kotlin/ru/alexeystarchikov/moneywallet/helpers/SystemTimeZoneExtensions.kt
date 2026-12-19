package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

fun systemTimeZone(): TimeZone = TimeZoneContext.System.currentTimeZone()

/** Around DST changes the offset before the transition is used, same as java.time. */
fun LocalDateTime.toSystemInstant(): Instant =
    toInstant(systemTimeZone(), TransitionHandler.USE_OFFSET_BEFORE)

/** Epoch milliseconds of this date and time in the system time zone. */
fun LocalDateTime.toEpochMilliseconds(): Long = toSystemInstant().toEpochMilliseconds()

fun Instant.toSystemLocalDateTime(): LocalDateTime = toLocalDateTime(systemTimeZone())
