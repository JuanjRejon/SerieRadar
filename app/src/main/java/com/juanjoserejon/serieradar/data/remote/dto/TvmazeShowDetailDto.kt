package com.juanjoserejon.serieradar.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TvmazeShowDetailDto(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("url") val url: String,
    @SerialName("genres") val genres: List<String>? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("premiered") val premiered: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("image") val image: TvmazeImageDto? = null,
)
