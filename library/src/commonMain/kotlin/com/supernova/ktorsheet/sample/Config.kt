package com.supernova.ktorsheet.sample

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data class representing the configuration from the Google Sheet
 */
@Serializable
data class Config(
    @SerialName("throughput_threshold")
    val throughput_threshold: Double,
    @SerialName("c_token")
    val c_token: String,
    val g_cookie: String,
    val latency_threshold: Double,
    val is_down: String,
    val down_reason: String,
    val minimum_version: Double,
    val latest_version_link: String,
    val timeout_retry_count: Int,
    val jira_labels: String,
    val forced_match_id: String,
    val forced_match_title: String,
    val order_by: String
)