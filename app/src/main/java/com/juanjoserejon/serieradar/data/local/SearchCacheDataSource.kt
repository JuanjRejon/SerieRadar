package com.juanjoserejon.serieradar.data.local

internal interface SearchCacheDataSource {
    /** Returns the stored entry, or null if it is missing or cannot be read. */
    suspend fun read(
        query: String,
    ): SearchCacheEntry?

    /** Replaces the complete entry when local storage is available. */
    suspend fun write(
        query: String,
        entry: SearchCacheEntry,
    )
}
