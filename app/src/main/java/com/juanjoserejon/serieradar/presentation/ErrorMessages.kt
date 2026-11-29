package com.juanjoserejon.serieradar.presentation

import androidx.annotation.StringRes
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.domain.model.DomainError

@StringRes
internal fun DomainError.Recoverable.messageRes(
    @StringRes defaultMessage: Int,
): Int = when (this) {
    DomainError.NoConnection -> {
        R.string.tvmaze_error_connection
    }

    DomainError.InvalidResponse -> {
        R.string.tvmaze_error_invalid_response
    }

    is DomainError.RateLimited -> {
        R.string.tvmaze_error_rate_limited
    }

    DomainError.ServiceUnavailable -> {
        defaultMessage
    }
}
