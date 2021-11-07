package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class AuthStateUnitTest {
    @ParameterizedTest(name = "Should be deterministic")
    @EnumSource(value = AuthState::class, names = ["WaitingToStart", "SignedIn", "NeedToSignIn"])
    fun shouldBeDeterministic(state: AuthState) {
        Assertions.assertTrue(state.isDeterministic())
    }

    @ParameterizedTest(name = "Should not be deterministic")
    @EnumSource(value = AuthState::class, mode = EnumSource.Mode.EXCLUDE, names = ["WaitingToStart", "SignedIn", "NeedToSignIn"])
    fun shouldNotBeDeterministic(state: AuthState) {
        Assertions.assertFalse(state.isDeterministic())
    }
}
