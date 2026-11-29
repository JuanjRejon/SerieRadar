package com.juanjoserejon.serieradar.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Captures the exception thrown by the call itself, even if its job is canceled. */
internal suspend fun CoroutineScope.captureFailureInChild(
    call: suspend () -> Any?,
): Throwable? {
    val failure = CompletableDeferred<Throwable?>()
    launch {
        failure.complete(runCatching { call() }.exceptionOrNull())
    }
    return failure.await()
}
