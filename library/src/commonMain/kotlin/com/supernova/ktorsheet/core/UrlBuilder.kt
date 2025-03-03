package com.supernova.ktorsheet.core

import io.ktor.client.request.HttpRequest
import io.ktor.http.URLBuilder

/**
 * Builder for Google Sheets query URLs
 */
class UrlBuilder(
    private val request: HttpRequest,
    private val docId: String,
    private val sheetName: String,
    private val params: String,
    private val columnMap: Map<String, String>
) {
    fun build(): String {
        // Parse and build the query URL for Google Sheets API
        val queryParams = parseQueryParams(params)
        
        // Build the base URL
        val baseUrl = "https://docs.google.com/spreadsheets/d/$docId/gviz/tq"
        
        // Add required parameters
        val urlBuilder = URLBuilder(baseUrl).apply {
            parameters.append("tqx", "out:csv")
            parameters.append("sheet", sheetName)
            
            // Add query if present
            val query = buildQuery(queryParams)
            if (query.isNotEmpty()) {
                parameters.append("tq", query)
            }
        }
        
        return urlBuilder.buildString()
    }
    
    private fun parseQueryParams(params: String): Map<String, String> {
        val queryString = params.substringAfter("?", "")
        if (queryString.isEmpty()) return emptyMap()
        
        return queryString.split("&").mapNotNull { param ->
            val parts = param.split("=", limit = 2)
            if (parts.size == 2) {
                parts[0] to parts[1]
            } else null
        }.toMap()
    }
    
    private fun buildQuery(params: Map<String, String>): String {
        // Support for various query components
        val whereClause = params["where"]?.let { transformWhereClause(it) } ?: ""
        val selectClause = params["select"]?.let { transformSelectClause(it) } ?: "select *"
        val orderByClause = params["orderBy"]?.let { transformOrderByClause(it) } ?: ""
        val limitClause = params["limit"]?.let { "limit $it" } ?: ""
        val offsetClause = params["offset"]?.let { "offset $it" } ?: ""
        
        return listOf(
            selectClause, 
            whereClause, 
            orderByClause, 
            limitClause,
            offsetClause
        )
        .filter { it.isNotEmpty() }
        .joinToString(" ")
    }
    
    private fun transformWhereClause(whereClause: String): String {
        var result = whereClause
        for ((key, value) in columnMap) {
            result = result.replace(key, value, ignoreCase = true)
        }
        return "where $result"
    }
    
    private fun transformSelectClause(selectClause: String): String {
        if (selectClause == "*") return "select *"
        
        val columns = selectClause.split(",").map { it.trim() }
        val mappedColumns = columns.map { colName ->
            // Support for functions like COUNT, SUM, etc.
            val functionMatch = "^(\\w+)\\((.+)\\)$".toRegex().find(colName)
            if (functionMatch != null) {
                val (function, argument) = functionMatch.destructured
                "$function(${mapColumnName(argument)})"
            } else {
                mapColumnName(colName)
            }
        }
        
        return "select ${mappedColumns.joinToString(", ")}"
    }
    
    private fun mapColumnName(colName: String): String {
        return columnMap[colName] ?: colName
    }
    
    private fun transformOrderByClause(orderByClause: String): String {
        val orderByParts = orderByClause.split(",")
        val mappedParts = orderByParts.map { part ->
            val trimmedPart = part.trim()
            val parts = trimmedPart.split(" ", limit = 2)
            val columnName = parts[0]
            val direction = if (parts.size > 1) " ${parts[1]}" else ""
            
            val mappedColumn = columnMap[columnName] ?: columnName
            "$mappedColumn$direction"
        }
        
        return "order by ${mappedParts.joinToString(", ")}"
    }
} 