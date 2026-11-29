package com.juanjoserejon.serieradar.data.local.room

import android.database.sqlite.SQLiteException
import com.juanjoserejon.serieradar.data.local.SearchCacheDataSource
import com.juanjoserejon.serieradar.data.local.SearchCacheEntry
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class SearchCacheDataSourceImpl(
    private val dao: SearchCacheDao,
) : SearchCacheDataSource {
    override suspend fun read(
        query: String,
    ): SearchCacheEntry? {
        return try {
            dao.read(query)?.toCacheEntry()
        } catch (_: SQLiteException) {
            currentCoroutineContext().ensureActive()
            null
        }
    }

    override suspend fun write(
        query: String,
        entry: SearchCacheEntry,
    ) {
        val cachedSearch = entry.toCacheWithResults(query)
        try {
            dao.replace(cachedSearch)
        } catch (_: SQLiteException) {
            currentCoroutineContext().ensureActive()
        }
    }
}

private fun SearchCacheWithResults.toCacheEntry(): SearchCacheEntry = SearchCacheEntry(
    shows = results.sortedBy { it.position }.map { it.toDomain() },
    updatedAtMillis = search.updatedAtMillis,
)

private fun SearchCacheEntry.toCacheWithResults(
    query: String,
): SearchCacheWithResults = SearchCacheWithResults(
    search = SearchCacheEntity(query = query, updatedAtMillis = updatedAtMillis),
    results = shows.mapIndexed { position, show ->
        SearchCacheResultEntity(
            query = query,
            position = position,
            id = show.id,
            name = show.name,
            premiereYear = show.premiereYear,
        )
    },
)

private fun SearchCacheResultEntity.toDomain(): TvShowSummary = TvShowSummary(
    id = id,
    name = name,
    premiereYear = premiereYear,
)
