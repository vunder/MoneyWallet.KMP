package ru.alexeystarchikov.moneywallet.main_screen

import androidx.lifecycle.Lifecycle.Event
import kotlin.test.Test
import kotlin.test.assertEquals

class PinLockPolicyTest {

    private fun PinLockPolicy.replay(
        vararg events: Event,
        lockInBackground: Boolean = true,
        locked: Boolean = false
    ): List<Boolean> = events.map { shouldLock(it, lockInBackground, locked) }

    @Test
    fun locksWhenReturningFromBackground() {
        val result = PinLockPolicy().replay(Event.ON_PAUSE, Event.ON_STOP, Event.ON_START, Event.ON_RESUME)

        assertEquals(listOf(false, false, true, false), result)
    }

    @Test
    fun doesNotLockWhenOnlyPaused() {
        // FaceID prompt on iOS pauses the app without sending it to background
        val result = PinLockPolicy().replay(Event.ON_PAUSE, Event.ON_RESUME)

        assertEquals(listOf(false, false), result)
    }

    @Test
    fun doesNotLockOnFirstStart() {
        val result = PinLockPolicy().replay(Event.ON_CREATE, Event.ON_START, Event.ON_RESUME)

        assertEquals(listOf(false, false, false), result)
    }

    @Test
    fun locksOnEveryReturnFromBackground() {
        // An unlock in between must not skip the next lock (iOS shortcut regression)
        val policy = PinLockPolicy()
        policy.replay(Event.ON_PAUSE, Event.ON_RESUME)
        val first = policy.replay(Event.ON_PAUSE, Event.ON_STOP, Event.ON_START)
        val second = policy.replay(Event.ON_PAUSE, Event.ON_STOP, Event.ON_START)

        assertEquals(listOf(false, false, true), first)
        assertEquals(listOf(false, false, true), second)
    }

    @Test
    fun doesNotLockWhenLockInBackgroundIsOff() {
        val result = PinLockPolicy()
            .replay(Event.ON_STOP, Event.ON_START, lockInBackground = false)

        assertEquals(listOf(false, false), result)
    }

    @Test
    fun doesNotLockWhenAlreadyLocked() {
        val result = PinLockPolicy().replay(Event.ON_STOP, Event.ON_START, locked = true)

        assertEquals(listOf(false, false), result)
    }
}
