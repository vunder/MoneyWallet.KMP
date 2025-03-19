package ru.alexeystarchikov.moneywallet

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
    override val deviceName: String = "?"
}

actual fun getPlatform(): Platform = JVMPlatform()