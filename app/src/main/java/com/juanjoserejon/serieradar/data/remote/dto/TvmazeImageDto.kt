package com.juanjoserejon.serieradar.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TvmazeImageDto(
    @SerialName("original") val original: String? = null,
    @SerialName("medium") val medium: String? = null,
)
