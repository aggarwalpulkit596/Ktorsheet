package com.supernova.ktorsheet.utils

/**
 * Utility to identify data types from string values
 */
object TypeIdentifier {
    
    /**
     * Checks if the given string represents an integer value
     */
    fun isInteger(value: String): Boolean {
        return try {
            value.toLong()
            true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Checks if the given string represents a boolean value
     */
    fun isBoolean(value: String): Boolean {
        return value.equals("true", ignoreCase = true) || 
               value.equals("false", ignoreCase = true)
    }
    
    /**
     * Checks if the given string represents a double value
     */
    fun isDouble(value: String): Boolean {
        return try {
            value.toDouble()
            true
        } catch (e: Exception) {
            false
        }
    }
} 