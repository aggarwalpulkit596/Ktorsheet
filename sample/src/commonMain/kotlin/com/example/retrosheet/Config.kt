package com.example.retrosheet

import kotlinx.serialization.Serializable

/**
 * Data class representing the configuration from the Google Sheet
 */
@Serializable
data class Config(
    val throughput_threshold: Double,
    val c_token: String,
    val g_cookie: String,
    val latency_threshold: Double,
    val is_down: String,
    val down_reason: String,
    val minimum_version: String,
    val latest_version_link: String,
    val timeout_retry_count: Int,
    val jira_labels: String,
    val forced_match_id: String,
    val forced_match_title: String,
    val order_by: String
)