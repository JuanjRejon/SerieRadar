package com.juanjoserejon.serieradar.data.mapping

import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowSummaryDto
import com.juanjoserejon.serieradar.domain.model.TvShowDetail
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import kotlinx.collections.immutable.toImmutableList
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val premiereDatePattern = Regex("""\d{4}-\d{2}-\d{2}""")

internal fun List<TvmazeSearchResultDto>.toDomain(): List<TvShowSummary>? {
    if (isEmpty()) return emptyList()
    return mapNotNull { it.tvShow.toDomain() }
        .distinctBy { it.id }
        .takeIf { it.isNotEmpty() }
}

private fun TvmazeShowSummaryDto.toDomain(): TvShowSummary? {
    if (id <= 0 || name.isBlank()) return null
    return TvShowSummary(
        id = id,
        name = name,
        premiereYear = premiered.asPremiereDate()?.take(4)?.toIntOrNull()
    )
}

internal fun TvmazeShowDetailDto.toDomain(): TvShowDetail? {
    if (id <= 0 || name.isBlank()) return null
    val sourceUrl = url.toHttpUrlOrNull()?.toString() ?: return null

    return TvShowDetail(
        id = id,
        name = name,
        genres = genres.orEmpty().toImmutableList(),
        language = language?.takeUnless { it.isBlank() },
        premiereDate = premiered.asPremiereDate(),
        status = status?.takeUnless { it.isBlank() },
        imageUrl = image?.original.asHttpsUrl() ?: image?.medium.asHttpsUrl(),
        sourceUrl = sourceUrl
    )
}

private fun String?.asPremiereDate(): String? = this?.takeIf(premiereDatePattern::matches)

private fun String?.asHttpsUrl(): String? =
    this?.toHttpUrlOrNull()?.takeIf { it.isHttps }?.toString()
