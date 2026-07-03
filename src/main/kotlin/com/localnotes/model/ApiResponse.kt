package com.localnotes.model

import kotlinx.serialization.Serializable

@Serializable
data class HealthResponse(
    val status: String,
    val uptime: Long,
    val noteCount: Int
)

@Serializable
data class ErrorResponse(
    val error: String
)
