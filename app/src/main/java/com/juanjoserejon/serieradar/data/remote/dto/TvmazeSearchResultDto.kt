package com.juanjoserejon.serieradar.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TvmazeSearchResultDto(
    @SerialName("show") val tvShow: TvmazeShowSummaryDto,
)
