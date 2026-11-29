package com.juanjoserejon.serieradar.data.remote

import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface TvmazeApi {
    @GET("search/shows")
    suspend fun searchTvShows(
        @Query("q") query: String,
    ): Response<List<TvmazeSearchResultDto>>

    @GET("shows/{id}")
    suspend fun getTvShowDetail(
        @Path("id") id: Int,
    ): Response<TvmazeShowDetailDto>
}
