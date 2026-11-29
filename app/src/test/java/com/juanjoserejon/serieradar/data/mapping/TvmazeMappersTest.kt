package com.juanjoserejon.serieradar.data.mapping

import com.juanjoserejon.serieradar.data.remote.dto.TvmazeImageDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeSearchResultDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowDetailDto
import com.juanjoserejon.serieradar.data.remote.dto.TvmazeShowSummaryDto
import com.juanjoserejon.serieradar.domain.model.TvShowSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TvmazeMappersTest {
    private val summary = TvmazeShowSummaryDto(
        id = 526,
        name = "The Office",
        premiered = "2005-03-24",
    )
    private val detail = TvmazeShowDetailDto(
        id = summary.id,
        name = summary.name,
        url = "https://www.tvmaze.com/shows/526/the-office",
        premiered = summary.premiered,
    )

    @Test
    fun `GIVEN a non-positive show ID WHEN mapping search and detail THEN both results are invalid`() {
        // Given
        val invalidSummary = summary.copy(
            id = 0,
        )
        val invalidDetail = detail.copy(
            id = 0,
        )
        val matches = listOf(TvmazeSearchResultDto(invalidSummary))

        // When
        val mappedMatches = matches.toDomain()
        val mappedDetail = invalidDetail.toDomain()

        // Then
        assertNull(mappedMatches)
        assertNull(mappedDetail)
    }

    @Test
    fun `GIVEN a blank show name WHEN mapping search and detail THEN both results are invalid`() {
        // Given
        val invalidSummary = summary.copy(
            name = " \t ",
        )
        val invalidDetail = detail.copy(
            name = " \t ",
        )

        // When
        val mappedMatches = listOf(TvmazeSearchResultDto(invalidSummary)).toDomain()
        val mappedDetail = invalidDetail.toDomain()

        // Then
        assertNull(mappedMatches)
        assertNull(mappedDetail)
    }

    @Test
    fun `GIVEN invalid and duplicate matches WHEN mapping search THEN it keeps the first valid match per ID in API order`() {
        // Given
        val invalid = summary.copy(
            name = " ",
        )
        val duplicate = summary.copy(
            name = "Duplicate title",
        )
        val secondShow = TvmazeShowSummaryDto(id = 88, name = "Another show")
        val matches = listOf(
            TvmazeSearchResultDto(invalid),
            TvmazeSearchResultDto(summary),
            TvmazeSearchResultDto(duplicate),
            TvmazeSearchResultDto(secondShow),
        )

        // When
        val result = matches.toDomain()

        // Then
        val expected = listOf(
            TvShowSummary(id = 526, name = "The Office", premiereYear = 2005),
            TvShowSummary(id = 88, name = "Another show", premiereYear = null),
        )
        assertEquals(expected, result)
    }

    @Test
    fun `GIVEN valid and invalid premiere dates WHEN mapping search and detail THEN only the canonical date is kept`() {
        // Given
        val dates = listOf("2005-03-24", "2005", "2005/03/24", "abcd-ef-gh", "", null)
        val matches = dates.mapIndexed { index, date ->
            TvmazeSearchResultDto(
                tvShow = summary.copy(
                    id = summary.id + index,
                    premiered = date,
                ),
            )
        }
        val details = dates.map { date ->
            detail.copy(
                premiered = date,
            )
        }

        // When
        val mappedMatches = matches.toDomain()
        val mappedDetails = details.map { it.toDomain() }

        // Then
        val premiereYears = assertNotNull(mappedMatches).map { it.premiereYear }
        val premiereDates = mappedDetails.map { assertNotNull(it).premiereDate }
        assertEquals(listOf(2005, null, null, null, null, null), premiereYears)
        assertEquals(listOf("2005-03-24", null, null, null, null, null), premiereDates)
    }

    @Test
    fun `GIVEN blank language and status WHEN mapping detail THEN both fields are absent`() {
        // Given
        val detailWithBlankFields = detail.copy(
            language = "   ",
            status = " \t ",
        )

        // When
        val mappedDetail = detailWithBlankFields.toDomain()

        // Then
        val show = assertNotNull(mappedDetail)
        assertNull(show.language)
        assertNull(show.status)
    }

    @Test
    fun `GIVEN two HTTPS posters WHEN mapping detail THEN it prefers the original poster`() {
        // Given
        val original = "https://static.tvmaze.com/poster.jpg"
        val detailWithPosters = detail.copy(
            image = TvmazeImageDto(
                original = original,
                medium = "https://static.tvmaze.com/poster-medium.jpg",
            ),
        )

        // When
        val mappedDetail = detailWithPosters.toDomain()

        // Then
        assertEquals(original, assertNotNull(mappedDetail).imageUrl)
    }

    @Test
    fun `GIVEN no usable HTTPS posters WHEN mapping detail THEN there is no image URL`() {
        // Given
        val detailWithUnusablePosters = detail.copy(
            image = TvmazeImageDto(
                original = "http://static.tvmaze.com/poster.jpg",
                medium = "invalid URL",
            ),
        )

        // When
        val mappedDetail = detailWithUnusablePosters.toDomain()

        // Then
        assertNull(assertNotNull(mappedDetail).imageUrl)
    }

    @Test
    fun `GIVEN an invalid attribution URL WHEN mapping detail THEN the result is invalid`() {
        // Given
        val invalidDetail = detail.copy(
            url = "invalid URL",
        )

        // When
        val result = invalidDetail.toDomain()

        // Then
        assertNull(result)
    }
}
