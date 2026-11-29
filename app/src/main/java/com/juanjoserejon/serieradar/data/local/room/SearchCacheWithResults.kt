package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Embedded
import androidx.room.Relation

internal data class SearchCacheWithResults(
    @Embedded val search: SearchCacheEntity,
    @Relation(parentColumn = "query", entityColumn = "query")
    val results: List<SearchCacheResultEntity>,
)
