package com.juanjoserejon.serieradar.data.repository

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

internal class TvShowRepositoryImpl(
    private val remote: TvShowDataSource,
) : TvShowRepository {
    override suspend fun searchTvShows(
        query: String,
    ): DomainResult<List<TvShowSummary>> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return DomainResult.Success(emptyList())

        return fetch(request = { remote.searchTvShows(normalizedQuery) }) { it.toDomain() }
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
