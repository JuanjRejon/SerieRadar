package com.juanjoserejon.serieradar.data.remote

import kotlin.time.Duration

internal sealed interface RemoteResult<out T> {
    data class Success<T>(
        val value: T,
    ) : RemoteResult<T>

    data class HttpFailure(
        val statusCode: Int,
    ) : RemoteResult<Nothing>

    data class RateLimited(
        val retryAfter: Duration,
    ) : RemoteResult<Nothing>

    data object ConnectionFailure : RemoteResult<Nothing>
    data object InvalidResponse : RemoteResult<Nothing>
}
