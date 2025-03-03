package com.supernova.ktorsheet.utils

/**
 * Utility for working with Key-Value data
 */
object KeyValueUtils {
    /**
     * Transforms a CSV like key-value format to a JSON array format
     * Each row becomes a key-value object in the array
     */
    fun transform(csv: String): String {
        val lines = csv.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return "[]"
        }

        // Skip header row (first line)
        val dataLines = if (lines.size > 1) lines.subList(1, lines.size) else emptyList()
        if (dataLines.isEmpty()) {
            return "[]"
        }

        return buildString {
            append("[")
            for (i in dataLines.indices) {
                val line = dataLines[i]
                val keyAndValue = line.split(",", limit = 2)
                if (keyAndValue.size == 2) {
                    val key = keyAndValue[0].trim('"')
                    val value = keyAndValue[1].trim('"')
                    append("{\"key\":\"$key\",\"value\":\"$value\"}")
                    if (i < dataLines.size - 1) {
                        append(",")
                    }
                }
            }
            append("]")
        }
    }
} 