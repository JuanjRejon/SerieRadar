package com.juanjoserejon.serieradar.data.repository

import com.juanjoserejon.serieradar.data.local.SearchCacheDataSource
import com.juanjoserejon.serieradar.data.local.SearchCacheEntry
import com.juanjoserejon.serieradar.data.mapping.toDomain
import com.juanjoserejon.serieradar.data.remote.RemoteResult
import com.juanjoserejon.serieradar.data.remote.TvShowDataSource
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val DEFAULT_CACHE_TTL = 3.minutes

internal class TvShowRepositoryImpl(
    private val remote: TvShowDataSource,
    private val cache: SearchCacheDataSource,
    private val clock: Clock,
    private val cacheTtl: Duration = DEFAULT_CACHE_TTL,
) : TvShowRepository {
    override suspend fun searchTvShows(
        query: String,
    ): DomainResult<List<TvShowSummary>> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return DomainResult.Success(emptyList())

        val cached = cache.read(normalizedQuery)
        currentCoroutineContext().ensureActive()
        if (cached != null) {
            val age = clock.now() - Instant.fromEpochMilliseconds(cached.updatedAtMillis)
            if (age >= Duration.ZERO && age < cacheTtl) {
                return DomainResult.Success(cached.shows)
            }
        }

        val result = fetch(request = { remote.searchTvShows(normalizedQuery) }) { it.toDomain() }
        if (result is DomainResult.Success) {
            currentCoroutineContext().ensureActive()
            cache.write(
                query = normalizedQuery,
                entry = SearchCacheEntry(
                    shows = result.value,
                    updatedAtMillis = clock.now().toEpochMilliseconds(),
                ),
            )
        }
        return result
    }

    override suspend fun getTvShowDetail(
        id: Int,
    ): DomainResult<TvShowDetail> = fetch(
        notFoundError = DomainError.NotFound,
        request = { remote.getTvShowDetail(id) }
    ) { detail -> detail.takeIf { it.id == id }?.toDomain() }

    private suspend fun <T : Any, R : Any> fetch(
        notFoundError: DomainError = DomainError.ServiceUnavailable,
        request: suspend () -> RemoteResult<T>,
        map: (T) -> R?,
    ): DomainResult<R> {
        currentCoroutineContext().ensureActive()
        val response = request()
        currentCoroutineContext().ensureActive()
        return when (response) {
            is RemoteResult.Success -> {
                val value = map(response.value) ?: return DomainResult.Failure(DomainError.InvalidResponse)
                DomainResult.Success(value)
            }
            is RemoteResult.HttpFailure -> DomainResult.Failure(
                if (response.statusCode == 404) notFoundError else DomainError.ServiceUnavailable,
            )
            is RemoteResult.RateLimited -> DomainResult.Failure(DomainError.RateLimited(response.retryAfter))
            RemoteResult.ConnectionFailure -> DomainResult.Failure(DomainError.NoConnection)
            RemoteResult.InvalidResponse -> DomainResult.Failure(DomainError.InvalidResponse)
        }
    }
}
