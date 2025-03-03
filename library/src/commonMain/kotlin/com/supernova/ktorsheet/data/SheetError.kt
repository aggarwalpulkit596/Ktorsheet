package com.supernova.ktorsheet.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a sheet-specific error
 */
@Serializable
data class SheetError(
    @SerialName("errors")
    val errors: List<ErrorDetails>,
    @SerialName("sheetName")
    var sheetName: String? = null
)

/**
 * Represents detailed error information
 */
@Serializable
data class ErrorDetails(
    @SerialName("detailed_message")
    val detailedMessage: String,
    @SerialName("human_message")
    var humanMessage: String? = null
)