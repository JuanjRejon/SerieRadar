package com.juanjoserejon.serieradar.domain.model

import kotlin.time.Duration

sealed interface DomainError {
    sealed interface Recoverable : DomainError

    data object InvalidTvShowId : DomainError
    data object NotFound : DomainError
    data object NoConnection : Recoverable
    data object InvalidResponse : Recoverable
    data object ServiceUnavailable : Recoverable

    /** [retryAfter] is the minimum wait before retrying, when known. */
    data class RateLimited(
        val retryAfter: Duration?,
    ) : Recoverable
}