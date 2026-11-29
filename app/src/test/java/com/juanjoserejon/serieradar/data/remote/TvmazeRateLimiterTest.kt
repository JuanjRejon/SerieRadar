package com.juanjoserejon.serieradar.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class TvmazeRateLimiterTest {
    @Test
    fun `GIVEN an active cooldown WHEN another response asks for less time THEN it keeps the longer limit`() {
        // Given
        val timeSource = TestTimeSource()
        val rateLimiter = TvmazeRateLimiter(timeSource)
        rateLimiter.registerLimit(8.seconds)
        timeSource += 1.seconds

        // When
        val retryAfter = rateLimiter.registerLimit(1.seconds)

        // Then
        assertEquals(7.seconds, retryAfter)
        assertEquals(7.seconds, rateLimiter.remainingDelay())
    }
}
