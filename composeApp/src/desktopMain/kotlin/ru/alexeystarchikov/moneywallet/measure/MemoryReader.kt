package ru.alexeystarchikov.moneywallet.measure

/**
 * A utility clas to read memory information from difference sources such as runtime, debug, and
 * proc.
 */
internal interface MemoryReader {
    /**
     * Returns the maximum amount of memory that the virtual machine will attempt to use, in KB.
     */
    fun maxHeapSize(): Long

    /**
     * Returns the total amount of memory in the Java virtual machine, in KB.
     */
    fun totalHeapSize(): Long

    /**
     * Returns the amount of free memory in the Java Virtual Machine, in KB.
     */
    fun freeHeapSize(): Long

    /**
     * Returns the total PSS (Proportional Set Size) of the process, in KB.
     */
    fun totalPss(): Int

    /**
     * Returns the Resident Set Size (RSS) of the process, in KB.
     */
    fun rss(): Long

    /**
     * Returns the total size of the native heap, in KB.
     */
    fun nativeTotalHeapSize(): Long

    /**
     * Returns the amount of free memory in the native heap, in KB.
     */
    fun nativeFreeHeapSize(): Long
}

internal class DefaultMemoryReader(
    private val runtimeProvider: Runtime
) : MemoryReader {
    override fun maxHeapSize() = runtimeProvider.maxMemory() / BYTES_TO_KB_FACTOR

    override fun totalHeapSize() = runtimeProvider.totalMemory() / BYTES_TO_KB_FACTOR

    override fun freeHeapSize() = runtimeProvider.freeMemory() / BYTES_TO_KB_FACTOR

    override fun totalPss(): Int = 0

    override fun rss(): Long {
        val bean = java.lang.management.ManagementFactory.getMemoryMXBean()
        return bean.nonHeapMemoryUsage.used / BYTES_TO_KB_FACTOR
    }

    override fun nativeTotalHeapSize(): Long {
        val bean = java.lang.management.ManagementFactory.getMemoryMXBean()
        return bean.heapMemoryUsage.max / BYTES_TO_KB_FACTOR
    }

    override fun nativeFreeHeapSize(): Long {
        val bean = java.lang.management.ManagementFactory.getMemoryMXBean()
        return (bean.heapMemoryUsage.max - bean.heapMemoryUsage.used) / BYTES_TO_KB_FACTOR
    }

    companion object {
        const val BYTES_TO_KB_FACTOR = 1024
    }
}
