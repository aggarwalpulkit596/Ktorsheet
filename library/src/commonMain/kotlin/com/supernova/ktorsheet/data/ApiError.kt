package com.supernova.ktorsheet.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a generic API error
 */
@Serializable
data class ApiError(
    @SerialName("status")
    val status: Int,
    @SerialName("message")
    val message: String,
    @SerialName("error")
    val error: SheetError?
)
