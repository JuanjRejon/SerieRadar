package com.juanjoserejon.serieradar.data.remote

import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerializationException
import okhttp3.Headers
import retrofit2.Response
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val RETRY_AFTER = "Retry-After"
private const val TOO_MANY_REQUESTS = 429

internal class TvShowDataSourceImpl(
    private val api: TvmazeApi,
    private val clock: Clock,
    private val rateLimiter: TvmazeRateLimiter,
) : TvShowDataSource {
    override suspend fun searchTvShows(
        query: String,
    ): RemoteResult<List<TvmazeSearchResultDto>> =
        execute { api.searchTvShows(query) }

    override suspend fun getTvShowDetail(
        id: Int,
    ): RemoteResult<TvmazeShowDetailDto> =
        execute { api.getTvShowDetail(id) }

    private suspend fun <T : Any> execute(
        request: suspend () -> Response<T>,
    ): RemoteResult<T> {
        currentCoroutineContext().ensureActive()
        rateLimiter.remainingDelay()?.let { return RemoteResult.RateLimited(it) }

        return try {
            val response = request()
            response.errorBody()?.close()
            currentCoroutineContext().ensureActive()

            when {
                response.isSuccessful -> {
                    response.body()?.let { RemoteResult.Success(it) } ?: RemoteResult.InvalidResponse
                }

                response.code() == TOO_MANY_REQUESTS -> {
                    val retryAfter = rateLimiter.registerLimit(response.headers().retryAfter())
                    RemoteResult.RateLimited(retryAfter)
                }

                else -> {
                    RemoteResult.HttpFailure(response.code())
                }
            }
        } catch (_: SerializationException) {
            currentCoroutineContext().ensureActive()
            RemoteResult.InvalidResponse
        } catch (_: IOException) {
            currentCoroutineContext().ensureActive()
            RemoteResult.ConnectionFailure
        }
    }

    private fun Headers.retryAfter(): Duration? {
        val header = this[RETRY_AFTER] ?: return null
        val seconds = header.toLongOrNull()
        if (seconds != null) return seconds.takeIf { it >= 0 }?.seconds

        val date = getDate(RETRY_AFTER) ?: return null
        val deadline = Instant.fromEpochMilliseconds(date.time)
        return (deadline - clock.now()).coerceAtLeast(Duration.ZERO)
    }
}
