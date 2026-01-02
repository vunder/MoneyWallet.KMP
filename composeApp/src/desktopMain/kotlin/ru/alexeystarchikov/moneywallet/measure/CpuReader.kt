package ru.alexeystarchikov.moneywallet.measure

import java.lang.management.ManagementFactory

internal interface CpuReader {
    /**
     * Number of active cores in the device.
     */
    fun numCores(): Int

    /**
     * Clock speed of the device.
     */
    fun clockSpeed(): Long

    /**
     * Time since the device booted including device sleep. Measured in ms.
     */
    fun startTime(): Long

    /**
     * Time since the device booted including sleep. Measured in ms.
     */
    fun uptime(): Long

    /**
     *  Time spent executing code in user mode. Measured in Jiffies.
     */
    fun utime(): Long

    /**
     * Time spent executing code for child processes in user mode. Measured in Jiffies.
     */
    fun cutime(): Long

    /**
     * Time spent executing code for child processes in kernel mode. Measured in Jiffies.
     */
    fun cstime(): Long

    /**
     *  Time spent executing code in kernel mode. Measured in Jiffies.
     */
    fun stime(): Long

    /**
     * Average %CPU usage in the interfun set by [interval].
     */
    fun percentageUsage(): Double
}

internal class DefaultCpuReader() : CpuReader {
    override fun numCores(): Int {
        return Runtime.getRuntime().availableProcessors()
    }

    /**
     * Clock speed of the device.
     */
    override fun clockSpeed(): Long = 0

    /**
     * Time since the device booted including device sleep. Measured in ms.
     */
    override fun startTime(): Long {
        val bean = ManagementFactory.getRuntimeMXBean()
        return bean.startTime
    }

    /**
     * Time since the device booted including sleep. Measured in ms.
     */
    override fun uptime(): Long {
        val bean = ManagementFactory.getRuntimeMXBean()
        return bean.uptime
    }

    /**
     *  Time spent executing code in user mode. Measured in Jiffies.
     */
    override fun utime(): Long {
        val bean = ManagementFactory.getThreadMXBean()
        return bean.currentThreadUserTime
    }

    /**
     * Time spent executing code for child processes in user mode. Measured in Jiffies.
     */
    override fun cutime(): Long {
        val bean = ManagementFactory.getThreadMXBean()
        return bean.currentThreadCpuTime
    }

    /**
     * Time spent executing code for child processes in kernel mode. Measured in Jiffies.
     */
    override fun cstime(): Long = 0

    /**
     *  Time spent executing code in kernel mode. Measured in Jiffies.
     */
    override fun stime(): Long = 0

    /**
     * Average %CPU usage in the interfun set by [interval].
     */
    override fun percentageUsage(): Double {
        val bean = ManagementFactory.getOperatingSystemMXBean()
        return bean.systemLoadAverage
    }
}
