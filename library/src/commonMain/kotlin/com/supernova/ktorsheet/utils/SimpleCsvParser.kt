package com.supernova.ktorsheet.utils

/**
 * A simple CSV parser for non-JVM platforms
 */
class SimpleCsvParser(private val csvData: String) {
    
    /**
     * Parse CSV data into rows
     */
    fun parse(): List<List<String>> {
        val rows = csvData.lines().filter { it.isNotBlank() }
        return rows.map { row ->
            parseRow(row)
        }
    }
    
    /**
     * Parse a single CSV row, handling quoted fields correctly
     */
    private fun parseRow(row: String): List<String> {
        val fields = mutableListOf<String>()
        var currentField = StringBuilder()
        var inQuotes = false
        
        for (i in row.indices) {
            val char = row[i]
            
            when {
                char == '"' -> {
                    if (i + 1 < row.length && row[i + 1] == '"') {
                        // Handle escaped quotes
                        currentField.append('"')
                        i + 1 // Skip next quote
                    } else {
                        // Toggle quote state
                        inQuotes = !inQuotes
                    }
                }
                char == ',' && !inQuotes -> {
                    // End of field
                    fields.add(currentField.toString().trim())
                    currentField = StringBuilder()
                }
                else -> {
                    currentField.append(char)
                }
            }
        }
        
        // Add the last field
        fields.add(currentField.toString().trim())
        
        return fields
    }
} 