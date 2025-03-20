package ru.alexeystarchikov.moneywallet

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
    override val deviceName: String = "?"
    override val platform: String =
        "${System.getProperty("os.name")} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}\n" +
                "java.vm.name=${System.getProperty("java.vm.name")} java.vm.version=${
                    System.getProperty(
                        "java.vm.version"
                    )
                } java.runtime.version=${System.getProperty("java.runtime.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()