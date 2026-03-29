package ru.alexeystarchikov.moneywallet.helpers

actual object DeviceProperties {
    actual fun fill(properties: MutableMap<String, String>) {
        properties["StoreFlavor"] = "jvm-desktop"
        properties["OSName"] = System.getProperty("os.name")
        properties["OSVersion"] = System.getProperty("os.version")
        properties["OSArch"] = System.getProperty("os.arch")
        properties["JavaVersion"] = System.getProperty("java.version")
        properties["JavaVmName"] = System.getProperty("java.vm.name")
        properties["JavaVmVersion"] = System.getProperty("java.vm.version")
        properties["JavaRuntimeVersion"] = System.getProperty("java.runtime.version")
    }
}
