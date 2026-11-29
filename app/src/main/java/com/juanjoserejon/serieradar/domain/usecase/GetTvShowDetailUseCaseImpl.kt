package com.juanjoserejon.serieradar.domain.usecase

import com.juanjoserejon.serieradar.domain.model.DomainResult
import com.juanjoserejon.serieradar.domain.model.DomainError
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository

class GetTvShowDetailUseCaseImpl(
    private val repository: TvShowRepository,
) : GetTvShowDetailUseCase {
    override suspend fun invoke(
        id: Int,
    ): DomainResult<TvShowDetail> {
        if (id <= 0) return DomainResult.Failure(DomainError.InvalidTvShowId)
        return repository.getTvShowDetail(id)
    }
}
