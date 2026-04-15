package ru.alexeystarchikov.moneywallet.measure

import java.util.concurrent.ConcurrentLinkedDeque
import kotlin.time.Clock

internal class CpuMonitoringThread(
    private val queue: ConcurrentLinkedDeque<Pair<Long, CpuUsageData>>,
    private val cpuReader: CpuReader
) : Thread() {
    private var lastTimestamp = 0L

    override fun run() {
        while (isAlive && !isInterrupted) {
            val clock = Clock.System.now().toEpochMilliseconds()
            val cpuUsage = CpuUsageData(
                numCores = cpuReader.numCores(),
                clockSpeed = cpuReader.clockSpeed(),
                uptime = cpuReader.uptime(),
                utime = cpuReader.utime(),
                stime = cpuReader.stime(),
                cutime = cpuReader.cutime(),
                cstime = cpuReader.cstime(),
                interval = if (lastTimestamp == 0L) 0 else clock - lastTimestamp,
                percentageUsage = cpuReader.percentageUsage(),
                startTime = cpuReader.startTime()
            )
//            Log.d("MemoryMonitoringThread", "maxMemory=${memoryUsage.maxMemory}Kb usedMemory=${memoryUsage.usedMemory}Kb")
//            Log.d("MemoryMonitoringThread", "maxMemory=${runtime.maxMemory() / BYTES_TO_KB_FACTOR}Kb totalMemory=${runtime.totalMemory() / BYTES_TO_KB_FACTOR}Kb freeMemory=${runtime.freeMemory() / BYTES_TO_KB_FACTOR}Kb")
            lastTimestamp = clock
            queue.push(clock to cpuUsage)
            try {
                sleep(CPU_TRACKING_INTERVAL)
            } catch (ex: Throwable) {
                if (ex is InterruptedException)
                    break
            }
        }
    }

    companion object {
        const val CPU_TRACKING_INTERVAL = 3000L
    }
}
