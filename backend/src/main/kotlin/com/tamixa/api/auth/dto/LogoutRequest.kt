package com.tamixa.api.auth.dto

import jakarta.validation.constraints.Size

/** Optional logout body: clients that send their refresh token get it revoked too (older clients send nothing). */
data class LogoutRequest(
    @field:Size(max = 2048, message = "Refresh token must not exceed 2048 characters")
    val refreshToken: String? = null,
)
