package com.supernova.ktorsheet.utils

/**
 * Utility for working with Google Sheets
 */
object SheetUtils {
    /**
     * Converts column names to a map with alphabet keys (A, B, C, ...)
     */
    fun toLetterMap(vararg columns: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        columns.forEachIndexed { index, column ->
            val letter = getLetterFromPosition(index)
            map[column] = letter
        }
        return map
    }

    /**
     * Returns the column letter based on the index (0 -> A, 1 -> B, etc.)
     */
    private fun getLetterFromPosition(position: Int): String {
        return when {
            position < 26 -> {
                // A - Z
                (position + 65).toChar().toString()
            }
            else -> {
                // AA, AB, etc.
                val firstChar = ((position / 26) + 64).toChar()
                val secondChar = ((position % 26) + 65).toChar()
                "$firstChar$secondChar"
            }
        }
    }
} 