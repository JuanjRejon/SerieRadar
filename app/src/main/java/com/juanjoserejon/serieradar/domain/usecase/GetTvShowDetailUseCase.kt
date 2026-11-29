package com.juanjoserejon.serieradar.domain.usecase

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowDetail

interface GetTvShowDetailUseCase {
    /**
     * Loads a TV show's detail by its stable identifier.
     *
     * @param id The TV show identifier.
     * @return The TV show detail or a typed failure. A non-positive ID returns
     * [DomainError.InvalidTvShowId] without calling the repository.
     */
    suspend operator fun invoke(
        id: Int,
    ): DomainResult<TvShowDetail>
}
