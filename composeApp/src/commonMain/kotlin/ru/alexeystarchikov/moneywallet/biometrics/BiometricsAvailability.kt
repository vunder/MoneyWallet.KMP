package ru.alexeystarchikov.moneywallet.biometrics

sealed class BiometricsAvailability {
    data object Available : BiometricsAvailability()
    data object NoHardware : BiometricsAvailability()
    data object HardwareNotAvailable : BiometricsAvailability()
    data object NotEnrolled : BiometricsAvailability()
    data class UnknownStatus(val error: String) : BiometricsAvailability()
}