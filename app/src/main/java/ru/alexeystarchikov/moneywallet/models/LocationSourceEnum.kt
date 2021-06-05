package ru.alexeystarchikov.moneywallet.models

enum class LocationSourceEnum {
    None, Cellular, Satellite, WiFi, IPAddress, Unknown, Manual;

    override fun toString(): String {
        return when (this) {
            None -> "None"
            Cellular -> "Cellular"
            Satellite -> "Satellite"
            WiFi -> "WiFi"
            IPAddress -> "IPAddress"
            Unknown -> "Unknown"
            Manual -> "Manual"
        }
    }

    companion object {
        fun parse(s: String?): LocationSourceEnum {
            when (s) {
                "None" -> return None
                "Cellular" -> return Cellular
                "Satellite" -> return Satellite
                "WiFi" -> return WiFi
                "IPAddress" -> return IPAddress
                "Unknown" -> return Unknown
                "Manual" -> return Manual
            }
            return Unknown
        }
    }
}
