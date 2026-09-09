package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class TokenRefreshWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val wrapper: AuthLayerWrapper,
    private val crashLogger: CrashLogger
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        if (!wrapper.initialize()) {
            Log.d("TokenRefreshWorker", "starting sign-in scope")
            val channel = Channel<AuthState>()
            val job = Job()
            val handler = CoroutineExceptionHandler { context, throwable ->
                println("CoroutineExceptionHandler got $throwable")
                crashLogger.logError(throwable, "TokenRefreshWorker.CoroutineExceptionHandler")
            }
            val scope = CoroutineScope(Dispatchers.IO + job + handler)
            scope.launch {
                wrapper.state
                    .onEach { Log.d("TokenRefreshWorker", "wrapper.state=$it") }
                    .filter { it.isDeterministic() }
                    .collect { state ->
                        channel.send(state)
                        Log.d("TokenRefreshWorker", "cancelling collect")
                        cancel()
                    }
            }
            scope.launch {
                Log.d("TokenRefreshWorker", "receiving state in channel")
                if (channel.receive() == AuthState.SignedIn) {
                    Log.d("TokenRefreshWorker", "signed-in")
                    scope.cancel()
                }
            }
            scope.launch {
                delay(60.seconds)
                Log.d("TokenRefreshWorker", "cancelling await due to timeout")
                scope.cancel()
            }
            Log.d("TokenRefreshWorker", "starting to wait for sign-in to complete...")
            try {
                job.join()
            } catch (e: Throwable) {
                Log.d("TokenRefreshWorker", "error job wait - ${e.message}")
            }
            Log.d("TokenRefreshWorker", "sign-in to completed!")
        } else {
            Log.d("TokenRefreshWorker", "already signed-in")
        }
        Log.d("TokenRefreshWorker", "finishing worker")

        return Result.success()
    }

    companion object {
        fun launchPeriodically(context: Context) {
            Log.d("TokenRefreshWorker", "launchPeriodically")
            val syncRequest = PeriodicWorkRequest.Builder(
                TokenRefreshWorker::class.java,
                30L, // each half an hour
                TimeUnit.MINUTES
            )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    "BackupTokenRefresh",
                    ExistingPeriodicWorkPolicy.KEEP,
                    syncRequest
                )
        }

        fun cancel(context: Context) =
            WorkManager.getInstance(context).cancelUniqueWork("BackupTokenRefresh")
    }
}
