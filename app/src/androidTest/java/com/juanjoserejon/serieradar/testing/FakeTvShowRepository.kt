package com.juanjoserejon.serieradar.testing

import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import kotlinx.collections.immutable.persistentListOf
import java.util.concurrent.atomic.AtomicBoolean

internal class FakeTvShowRepository : TvShowRepository {
    private val americanShow = TvShowDetail(
        id = 526,
        name = "The Office",
        genres = persistentListOf("Comedy"),
        language = "English",
        premiereDate = "2005-03-24",
        status = "Ended",
        imageUrl = null,
        sourceUrl = "https://www.tvmaze.com/shows/526/the-office",
    )
    private val britishShow = americanShow.copy(
        id = 1292,
        premiereDate = "2001-07-09",
        sourceUrl = "https://www.tvmaze.com/shows/1292/the-office",
    )
    private val matches = listOf(
        TvShowSummary(id = britishShow.id, name = britishShow.name, premiereYear = 2001),
        TvShowSummary(id = americanShow.id, name = americanShow.name, premiereYear = 2005),
    )
    private val nextSearchFails = AtomicBoolean()

    fun setNextSearchFailure(
        enabled: Boolean,
    ) {
        nextSearchFails.set(enabled)
    }

    override suspend fun searchTvShows(
        query: String,
    ): DomainResult<List<TvShowSummary>> {
        if (nextSearchFails.getAndSet(false)) return DomainResult.Failure(DomainError.NoConnection)
        return DomainResult.Success(if (query.trim() == americanShow.name) matches else emptyList())
    }

    override suspend fun getTvShowDetail(
        id: Int,
    ): DomainResult<TvShowDetail> = when (id) {
        americanShow.id -> DomainResult.Success(americanShow)
        britishShow.id -> DomainResult.Success(britishShow)
        else -> DomainResult.Failure(DomainError.NotFound)
    }
}
