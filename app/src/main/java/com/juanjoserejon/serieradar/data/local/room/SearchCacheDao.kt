package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Dao
internal abstract class SearchCacheDao {
    @Transaction
    @Query("SELECT * FROM search_cache WHERE `query` = :query")
    abstract suspend fun read(
        query: String,
    ): SearchCacheWithResults?

    @Transaction
    open suspend fun replace(
        cachedSearch: SearchCacheWithResults,
    ) {
        currentCoroutineContext().ensureActive()
        upsertSearch(cachedSearch.search)
        deleteResults(cachedSearch.search.query)
        insertResults(cachedSearch.results)
        currentCoroutineContext().ensureActive()
    }

    @Upsert
    protected abstract suspend fun upsertSearch(
        entry: SearchCacheEntity,
    )

    @Query("DELETE FROM search_cache_results WHERE `query` = :query")
    protected abstract suspend fun deleteResults(
        query: String,
    )

    @Insert
    protected abstract suspend fun insertResults(
        results: List<SearchCacheResultEntity>,
    )
}
