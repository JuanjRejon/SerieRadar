package com.juanjoserejon.serieradar.data.local

import com.juanjoserejon.serieradar.domain.model.TvShowSummary

internal data class SearchCacheEntry(
    val shows: List<TvShowSummary>,
    val updatedAtMillis: Long,
)
