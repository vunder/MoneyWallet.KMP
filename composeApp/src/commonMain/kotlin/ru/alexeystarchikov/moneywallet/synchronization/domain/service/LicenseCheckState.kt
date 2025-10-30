package ru.alexeystarchikov.moneywallet.synchronization.domain.service

enum class LicenseCheckState {
    Unknown,
    SigningIn,
    GettingServerLicense,
    GettingLocalLicense,
    RegettingServerLicense,
    Done,
    NothingToDo
}
