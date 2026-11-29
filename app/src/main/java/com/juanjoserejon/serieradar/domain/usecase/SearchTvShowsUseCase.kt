package com.juanjoserejon.serieradar.domain.usecase

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowSummary

interface SearchTvShowsUseCase {
    /**
     * Searches for TV shows by name.
     *
     * @param query The name or partial name to search for.
     * @return Matches in relevance order or a typed failure. A blank query returns an empty list
     * without calling the repository.
     */
    suspend operator fun invoke(
        query: String,
    ): DomainResult<List<TvShowSummary>>
}
