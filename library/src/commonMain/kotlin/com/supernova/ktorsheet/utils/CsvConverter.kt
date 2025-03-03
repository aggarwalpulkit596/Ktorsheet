package com.supernova.ktorsheet.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/**
 * Multiplatform CSV to JSON converter
 */
object CsvConverter {
    
    /**
     * Converts CSV data to JSON
     * 
     * @param csvData The CSV data as a string
     * @param isReturnTypeList Whether the return type is a list or a single object
     * @param json The Json serializer instance
     * @return A JSON string representation of the CSV data, or null if the CSV is empty
     */
    fun convertCsvToJson(
        csvData: String,
        isReturnTypeList: Boolean,
        json: Json
    ): String? {
        if (csvData.isBlank()) return null
        
        // Parse CSV
        val rows = parseCsv(csvData)
        if (rows.isEmpty()) return null
        
        // Extract headers from the first row
        val headers = rows[0]
        
        // Process data rows (skip header row)
        val items = rows.drop(1).map { row ->
            buildJsonObject {
                headers.forEachIndexed { index, header ->
                    val value = if (index < row.size) row[index] else ""
                    
                    // Convert value to appropriate type
                    when {
                        value.isBlank() -> {
                            // Skip null/blank values
                        }
                        TypeIdentifier.isInteger(value) -> {
                            put(header, JsonPrimitive(value.toLong()))
                        }
                        TypeIdentifier.isBoolean(value) -> {
                            put(header, JsonPrimitive(value.toBoolean()))
                        }
                        TypeIdentifier.isDouble(value) -> {
                            put(header, JsonPrimitive(value.toDouble()))
                        }
                        else -> {
                            put(header, JsonPrimitive(value))
                        }
                    }
                }
            }
        }
        
        // Return appropriate JSON based on return type
        return when {
            items.isEmpty() -> null
            isReturnTypeList -> {
                val jsonArray = buildJsonArray { 
                    items.forEach { add(it) }
                }
                json.encodeToString(JsonArray.serializer(), jsonArray)
            }
            else -> {
                // Return first item for single object return types
                json.encodeToString(JsonObject.serializer(), items.first())
            }
        }
    }
    
    /**
     * Simple CSV parser that handles quoted values and commas within quotes
     */
    private fun parseCsv(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val lines = csv.lines()
        
        for (line in lines) {
            if (line.isBlank()) continue
            
            val values = mutableListOf<String>()
            var currentValue = StringBuilder()
            var inQuotes = false
            
            for (char in line) {
                when {
                    char == '"' -> {
                        inQuotes = !inQuotes
                    }
                    char == ',' && !inQuotes -> {
                        values.add(currentValue.toString().trim().removeSurrounding("\""))
                        currentValue = StringBuilder()
                    }
                    else -> {
                        currentValue.append(char)
                    }
                }
            }
            
            // Add the last value
            values.add(currentValue.toString().trim().removeSurrounding("\""))
            rows.add(values)
        }
        
        return rows
    }
} 