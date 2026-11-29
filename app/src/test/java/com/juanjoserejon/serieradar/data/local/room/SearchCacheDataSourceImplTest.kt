package com.juanjoserejon.serieradar.data.local.room

import android.database.sqlite.SQLiteException
import com.juanjoserejon.serieradar.data.captureFailureInChild
import com.juanjoserejon.serieradar.data.local.SearchCacheEntry
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SearchCacheDataSourceImplTest {
    private val dao = mockk<SearchCacheDao>()
    private val cache = SearchCacheDataSourceImpl(dao)
    private val emptyEntry = SearchCacheEntry(shows = emptyList(), updatedAtMillis = 123_456)

    @Test
    fun `GIVEN ordered results WHEN writing and reading an entry THEN order and timestamp are preserved`() = runTest {
        // Given
        val query = "The Office"
        val entry = SearchCacheEntry(
            shows = listOf(
                TvShowSummary(id = 526, name = "The Office", premiereYear = 2005),
                TvShowSummary(id = 1292, name = "The Office", premiereYear = null),
            ),
            updatedAtMillis = 123_456,
        )
        val cachedSearch = slot<SearchCacheWithResults>()
        coEvery { dao.replace(capture(cachedSearch)) } returns Unit
        coEvery { dao.read(query) } coAnswers {
            cachedSearch.captured.copy(
                results = cachedSearch.captured.results.reversed(),
            )
        }

        // When
        cache.write(query, entry)
        val restored = cache.read(query)

        // Then
        assertEquals(SearchCacheEntity(query, entry.updatedAtMillis), cachedSearch.captured.search)
        assertEquals(listOf(0, 1), cachedSearch.captured.results.map { it.position })
        assertEquals(listOf(query, query), cachedSearch.captured.results.map { it.query })
        assertEquals(entry, restored)
    }

    @Test
    fun `GIVEN stored empty results WHEN reading the cache THEN an empty entry is returned`() = runTest {
        // Given
        val query = "Unknown title"
        val updatedAtMillis = 123_456L
        coEvery { dao.read(query) } returns SearchCacheWithResults(
            search = SearchCacheEntity(query, updatedAtMillis),
            results = emptyList(),
        )

        // When
        val result = cache.read(query)

        // Then
        assertEquals(SearchCacheEntry(emptyList(), updatedAtMillis), result)
    }

    @Test
    fun `GIVEN no stored query WHEN reading the cache THEN it counts as a miss`() = runTest {
        // Given
        val query = "The Office"
        coEvery { dao.read(query) } returns null

        // When
        val result = cache.read(query)

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a SQLite read failure WHEN reading the cache THEN it counts as a miss`() = runTest {
        // Given
        val query = "The Office"
        coEvery { dao.read(query) } throws mockk<SQLiteException>()

        // When
        val result = cache.read(query)

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a SQLite write failure WHEN writing to the cache THEN the call completes normally`() = runTest {
        // Given
        coEvery { dao.replace(any()) } throws mockk<SQLiteException>()

        // When
        cache.write("The Office", emptyEntry)

        // Then
        coVerify(exactly = 1) { dao.replace(any()) }
    }

    @Test
    fun `GIVEN cancellation during a cache read WHEN SQLite fails THEN it propagates cancellation`() = runTest {
        // Given
        val query = "The Office"
        val error = mockk<SQLiteException>()
        coEvery { dao.read(query) } coAnswers {
            currentCoroutineContext().cancel()
            throw error
        }

        // When
        val failure = captureFailureInChild { cache.read(query) }

        // Then
        assertIs<CancellationException>(failure)
    }

    @Test
    fun `GIVEN cancellation during a cache write WHEN SQLite fails THEN it propagates cancellation`() = runTest {
        // Given
        val error = mockk<SQLiteException>()
        coEvery { dao.replace(any()) } coAnswers {
            currentCoroutineContext().cancel()
            throw error
        }

        // When
        val failure = captureFailureInChild { cache.write("The Office", emptyEntry) }

        // Then
        assertIs<CancellationException>(failure)
    }
}
