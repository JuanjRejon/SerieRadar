package com.juanjoserejon.serieradar.domain.model

/**
 * A TV show's detail. [premiereDate] has the format `YYYY-MM-DD` when known.
 * [imageUrl] is an optional HTTPS poster URL. [sourceUrl] is the public show page for attribution.
 */
data class TvShowDetail(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val language: String?,
    val premiereDate: String?,
    val status: String?,
    val imageUrl: String?,
    val sourceUrl: String,
)
