package com.juanjoserejon.serieradar.data.remote

import java.util.concurrent.atomic.AtomicReference
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private val DEFAULT_RETRY_AFTER = 3.seconds

internal class TvmazeRateLimiter(
    private val timeSource: TimeSource.WithComparableMarks,
) {
    private val retryDeadline = AtomicReference<ComparableTimeMark?>(null)

    fun remainingDelay(): Duration? =
        retryDeadline.get()?.let { -it.elapsedNow() }?.takeIf { it > Duration.ZERO }

    fun registerLimit(
        retryAfter: Duration?,
    ): Duration {
        val deadline = timeSource.markNow() + (retryAfter ?: DEFAULT_RETRY_AFTER)
        retryDeadline.updateAndGet { previous -> maxOf(previous ?: deadline, deadline) }
        return remainingDelay() ?: Duration.ZERO
    }
}
