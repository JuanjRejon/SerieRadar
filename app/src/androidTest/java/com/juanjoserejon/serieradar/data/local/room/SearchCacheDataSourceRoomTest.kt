package com.juanjoserejon.serieradar.data.local.room

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.juanjoserejon.serieradar.data.local.SearchCacheEntry
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchCacheDataSourceRoomTest {
    @Test
    fun givenCachedQueries_whenReplacingResults_thenStoresNewOrderAndTimestampForThatQuery() = runBlocking {
        // Given
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, SearchCacheDatabase::class.java).build()
        try {
            val cache = SearchCacheDataSourceImpl(database.searchCacheDao())
            val query = "The Office"
            val emptyQuery = "No matches"
            val americanShow = TvShowSummary(id = 526, name = "The Office", premiereYear = 2005)
            val britishShow = americanShow.copy(
                id = 1292,
                premiereYear = 2001,
            )
            val original = SearchCacheEntry(
                shows = listOf(americanShow, britishShow, TvShowSummary(id = 1, name = "Other match", premiereYear = null)),
                updatedAtMillis = 10_000,
            )
            val replacement = SearchCacheEntry(
                shows = listOf(britishShow, americanShow),
                updatedAtMillis = 20_000,
            )
            val emptyEntry = SearchCacheEntry(shows = emptyList(), updatedAtMillis = 15_000)
            cache.write(query, original)
            cache.write(emptyQuery, emptyEntry)
            assertEquals(original, cache.read(query))

            // When
            cache.write(query, replacement)

            // Then
            assertEquals(replacement, cache.read(query))
            assertEquals(emptyEntry, cache.read(emptyQuery))
            assertNull(cache.read("Never searched"))
        } finally {
            database.close()
        }
    }
}
