package ru.alexeystarchikov.moneywallet.synchronization.domain.service

enum class AuthState {
    /**
     * Initial state
     */
    None,

    /**
     * Waiting to start Auth process again
     * Set in case unresolvable sign-in error that required to restart sign in flow
     * E.g. some exception during getting App object, silent or interactive flow, or
     * user cancelled sign in process
     */
    WaitingToStart,
    GettingApp,
    GotApp,
    GettingAccount,
    GotAccount,
    GettingTokenSilently,
    NeedToSignIn,
    SigningIn,
    SignedIn,
    SigningOut,
    SignedOut;

    /**
     * Returns true in case state has value that could be used by UI
     */
    fun isDeterministic(): Boolean =
        this == WaitingToStart || this == NeedToSignIn || this == SignedIn
}
