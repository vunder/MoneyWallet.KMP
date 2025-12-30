package ru.alexeystarchikov.moneywallet.measure

import ru.alexeystarchikov.moneywallet.Log
import java.util.concurrent.ConcurrentLinkedDeque
import kotlin.time.Clock

internal class MemoryMonitoringThread(
    private val queue: ConcurrentLinkedDeque<Pair<Long, MemoryUsageAbsoluteData>>
) : Thread() {
    private val runtime = Runtime.getRuntime()
    private var lastTimestamp = 0L

    override fun run() {
        while (isAlive && !isInterrupted) {
            val clock = Clock.System.now().toEpochMilliseconds()
            val memoryUsage = MemoryUsageAbsoluteData(
                maxMemory = runtime.maxMemory() / 1024,
                usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024,
                interval = if (lastTimestamp == 0L) 0 else clock - lastTimestamp
            )
//            Log.d("MemoryMonitoringThread", "maxMemory=${memoryUsage.maxMemory}Kb usedMemory=${memoryUsage.usedMemory}Kb")
//            Log.d("MemoryMonitoringThread", "maxMemory=${runtime.maxMemory() / 1024}Kb totalMemory=${runtime.totalMemory() / 1024}Kb freeMemory=${runtime.freeMemory() / 1024}Kb")
            lastTimestamp = clock
            queue.push(clock to memoryUsage)
            try {
                sleep(2000)
            } catch (_: Throwable) {
            }
        }
    }
}
