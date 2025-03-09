package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import kotlin.test.*

class AuthStateUnitTest {
    @Test
    fun shouldBeDeterministic() {
        listOf(
            AuthState.WaitingToStart,
            AuthState.SignedIn,
            AuthState.NeedToSignIn
        ).forEach { state ->
            assertTrue(state.isDeterministic(), "$state should be deterministic")
        }
    }

    @Test
    fun shouldNotBeDeterministic() {
        (AuthState.entries - listOf(
            AuthState.WaitingToStart,
            AuthState.SignedIn,
            AuthState.NeedToSignIn
        )).forEach { state ->
            assertFalse(state.isDeterministic(), "$state should not be deterministic")
        }
    }
}
