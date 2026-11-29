package com.juanjoserejon.serieradar.data.local

internal class FakeSearchCacheDataSource : SearchCacheDataSource {
    private val entries = mutableMapOf<String, SearchCacheEntry>()

    override suspend fun read(
        query: String,
    ): SearchCacheEntry? = entries[query]

    override suspend fun write(
        query: String,
        entry: SearchCacheEntry,
    ) {
        entries[query] = entry
    }
}
