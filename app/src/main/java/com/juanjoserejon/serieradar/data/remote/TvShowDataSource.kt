package com.juanjoserejon.serieradar.data.remote

import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto

internal interface TvShowDataSource {
    suspend fun searchTvShows(
        query: String,
    ): RemoteResult<List<TvmazeSearchResultDto>>

    suspend fun getTvShowDetail(
        id: Int,
    ): RemoteResult<TvmazeShowDetailDto>
}
