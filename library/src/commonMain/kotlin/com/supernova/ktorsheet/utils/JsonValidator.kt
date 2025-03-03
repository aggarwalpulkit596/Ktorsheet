package com.supernova.ktorsheet.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Utility for JSON validation
 */
object JsonValidator {
    /**
     * Checks if a string is a valid JSON object
     */
    fun isValidJsonObject(data: String, json: Json): Boolean {
        return try {
            json.decodeFromString<JsonObject>(data)
            true
        } catch (e: Exception) {
            false
        }
    }
} 