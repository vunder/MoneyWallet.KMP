package ru.alexeystarchikov.moneywallet.measure

import java.util.concurrent.ConcurrentLinkedDeque
import kotlin.time.Clock

internal class MemoryMonitoringThread(
    private val queue: ConcurrentLinkedDeque<Pair<Long, MemoryUsageData>>,
    private val memoryReader: MemoryReader
) : Thread() {
    private var lastTimestamp = 0L

    override fun run() {
        while (isAlive && !isInterrupted) {
            val clock = Clock.System.now().toEpochMilliseconds()
            val memoryUsage = MemoryUsageData(
                javaMaxHeap = memoryReader.maxHeapSize(),
                javaTotalHeap = memoryReader.totalHeapSize(),
                javaFreeHeap = memoryReader.freeHeapSize(),
                totalPss = 0,
                rss = memoryReader.rss(),
                nativeTotalHeap = memoryReader.nativeTotalHeapSize(),
                nativeFreeHeap = memoryReader.nativeFreeHeapSize(),
                interval = if (lastTimestamp == 0L) 0 else clock - lastTimestamp
            )
//            Log.d("MemoryMonitoringThread", "maxMemory=${memoryUsage.maxMemory}Kb usedMemory=${memoryUsage.usedMemory}Kb")
//            Log.d("MemoryMonitoringThread", "maxMemory=${runtime.maxMemory() / BYTES_TO_KB_FACTOR}Kb totalMemory=${runtime.totalMemory() / BYTES_TO_KB_FACTOR}Kb freeMemory=${runtime.freeMemory() / BYTES_TO_KB_FACTOR}Kb")
            lastTimestamp = clock
            queue.push(clock to memoryUsage)
            try {
                sleep(MEMORY_TRACKING_INTERVAL)
            } catch (ex: Throwable) {
                if (ex is InterruptedException)
                    break
            }
        }
    }

    companion object {
        const val MEMORY_TRACKING_INTERVAL = 2000L
    }
}
