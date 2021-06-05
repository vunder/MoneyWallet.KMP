package ru.alexeystarchikov.moneywallet.synchronization.domain.service

enum class AuthState {
    Unknown,
    GettingApp,
    GotApp,
    GettingAccount,
    GotAccount,
    GettingTokenSilently,
    NeedToSignIn,
    SigningIn,
    SignedIn,
    SigningOut,
    SignedOut
}
