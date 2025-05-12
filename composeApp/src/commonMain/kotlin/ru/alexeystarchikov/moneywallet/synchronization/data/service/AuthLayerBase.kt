package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

abstract class AuthLayerBase(
    protected val name: String,
    protected val scopes: Array<String>,
    protected val timeService: TimeService
) : AuthLayerWrapper {
    private var _currentState = AuthState.None
    private val _state = MutableStateFlow(_currentState)
    private val states = ArrayList<AuthState>().apply {
        add(AuthState.None)
    }

    override val state: Flow<AuthState>
        get() = _state.asStateFlow()

    override val currentState: AuthState
        get() = _currentState

    override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
        checkTokenExpiration()
        if (states.first() <= AuthState.WaitingToStart || states.first() == AuthState.NeedToSignIn || states.first() == AuthState.SignedOut) {
            doSignin(canUseInteractiveFlow)
        }
        return states.first() == AuthState.SignedIn
    }

    protected abstract suspend fun doSignin(canUseInteractiveFlow: Boolean)

    override suspend fun initialize(): Boolean {
        checkTokenExpiration()
        if (states.first() <= AuthState.WaitingToStart || states.first() == AuthState.NeedToSignIn || states.first() == AuthState.SignedOut) {
            doSignin()
        }
        return states.first() == AuthState.SignedIn
    }

    protected abstract suspend fun doSignin()

    protected abstract suspend fun getTokenExpiration(): LocalDateTime?

    protected open suspend fun onTokenExpired() {}

    private suspend fun checkTokenExpiration() {
        val expired = getTokenExpiration()
        if (expired == null || timeService.getLocalDateTime() > expired) {
            onTokenExpired()
            restartState()
        }
    }

    protected fun updateState(value: AuthState) {
        states.add(0, value)
        _currentState = value
        _state.update { _currentState }
    }

    protected fun commitState(value: AuthState) {
        // Removing prev state (it is intermediate)
        states.removeAt(0)
        // Updating current state
        states.add(0, value)
        while (states.size > 2)
            states.removeAt(states.size - 1)
        _currentState = value
        _state.update { _currentState }
    }

    protected fun revertState() {
        states.removeAt(0)
        _currentState = states.first()
        _state.update { _currentState }
    }

    protected fun resetState() {
        states.clear()
        _currentState = AuthState.WaitingToStart
        states.add(0, _currentState)
        _state.update { _currentState }
    }

    private fun restartState() {
        states.clear()
        _currentState = AuthState.None
        states.add(0, _currentState)
        _state.update { _currentState }
    }
}
