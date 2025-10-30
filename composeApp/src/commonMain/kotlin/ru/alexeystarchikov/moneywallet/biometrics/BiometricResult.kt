package ru.alexeystarchikov.moneywallet.biometrics

sealed class BiometricResult {
    data object Success : BiometricResult()
    data object Cancelled : BiometricResult()
    data object UserCancelled : BiometricResult()
    data object TooManyAttempts : BiometricResult()
    data object Timeout : BiometricResult()
    data object NegativeButton : BiometricResult()
    data class Error(val error: String) : BiometricResult()
}