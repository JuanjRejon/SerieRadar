package com.juanjoserejon.serieradar.domain.repository

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary

interface TvShowRepository {
    /** Normalizes [query] and returns matching TV shows in relevance order. */
    suspend fun searchTvShows(
        query: String,
    ): DomainResult<List<TvShowSummary>>

    /** Loads the TV show identified by [id] independently of any search results. */
    suspend fun getTvShowDetail(
        id: Int,
    ): DomainResult<TvShowDetail>
}
