package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import java.util.*

abstract class AuthLayerBase(
    protected val name: String,
    protected val scopes: Array<String>
) : AuthLayerWrapper {
    private var _currentState = AuthState.None
    private val _state = MutableStateFlow(_currentState)
    private val states = Stack<AuthState>().apply {
        push(AuthState.None)
    }

    override val state: Flow<AuthState>
        get() = _state.asStateFlow()

    override val currentState: AuthState
        get() = _currentState

    override suspend fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean {
        checkTokenExpiration()
        if (states.peek() <= AuthState.WaitingToStart || states.peek() == AuthState.NeedToSignIn || states.peek() == AuthState.SignedOut) {
            doSignin(activity, canUseInteractiveFlow)
        }
        return states.peek() == AuthState.SignedIn
    }

    protected abstract suspend fun doSignin(activity: Activity, canUseInteractiveFlow: Boolean)

    override suspend fun initialize(context: Context): Boolean {
        checkTokenExpiration()
        if (states.peek() <= AuthState.WaitingToStart || states.peek() == AuthState.NeedToSignIn || states.peek() == AuthState.SignedOut) {
            doSignin(context)
        }
        return states.peek() == AuthState.SignedIn
    }

    protected abstract suspend fun doSignin(context: Context)

    protected abstract suspend fun getTokenExpiration(): Date?

    protected open suspend fun onTokenExpired() {}

    private suspend fun checkTokenExpiration() {
        val expired = getTokenExpiration()
        if (expired == null || Calendar.getInstance(Locale.getDefault()).time.after(expired)
        ) {
            onTokenExpired()
            restartState()
        }
    }

    protected fun updateState(value: AuthState) {
        states.push(value)
        _currentState = value
        _state.update { _currentState }
    }

    protected fun commitState(value: AuthState) {
        // Removing prev state (it is intermediate)
        states.pop()
        // Updating current state
        states.push(value)
        while (states.size > 2)
            states.removeAt(0)
        _currentState = value
        _state.update { _currentState }
    }

    protected fun revertState() {
        states.pop()
        _currentState = states.peek()
        _state.update { _currentState }
    }

    protected fun resetState() {
        states.clear()
        _currentState = AuthState.WaitingToStart
        states.push(_currentState)
        _state.update { _currentState }
    }

    private fun restartState() {
        states.clear()
        _currentState = AuthState.None
        states.push(_currentState)
        _state.update { _currentState }
    }
}
