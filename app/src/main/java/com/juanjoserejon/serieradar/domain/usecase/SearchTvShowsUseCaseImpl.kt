package com.juanjoserejon.serieradar.domain.usecase

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository

class SearchTvShowsUseCaseImpl(
    private val repository: TvShowRepository,
) : SearchTvShowsUseCase {
    override suspend fun invoke(
        query: String,
    ): DomainResult<List<TvShowSummary>> {
        if (query.isBlank()) return DomainResult.Success(emptyList())
        return repository.searchTvShows(query)
    }
}
