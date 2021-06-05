package ru.alexeystarchikov.moneywallet.helpers

import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.functions.Function
import org.reactivestreams.Publisher
import java.util.concurrent.TimeUnit
import kotlin.math.pow

class RetryWithDelay(private val maxRetries: Int, private val retryDelayMillis: Int = 1000) : Function<Flowable<Throwable?>, Publisher<*>> {
    private var retryCount: Int = 0

    override fun apply(throwableFlowable: Flowable<Throwable?>): Publisher<*> {
        return throwableFlowable.flatMap { throwable: Throwable? ->
            if (retryCount++ < maxRetries) {
                // When this Observable calls onNext, the original
                // Observable will be retried (i.e. re-subscribed).
                Flowable.timer((retryDelayMillis * (retryCount - 1).toDouble().pow(2.0)).toLong(),
                        TimeUnit.MILLISECONDS)
            }
            Flowable.error<Any?>(throwable)
        }
    }
}