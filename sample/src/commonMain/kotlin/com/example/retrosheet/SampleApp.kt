package com.example.retrosheet

import com.supernova.ktorsheet.withRetrosheetInterceptor
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/**
 * Sample application demonstrating Retrosheet usage with a Google Sheet
 */
object SampleApp {
    // Google Sheet document ID from the URL
    private const val SHEET_DOC_ID = ""

    // Base URL for Retrosheet API
    private const val BASE_URL = "https://docs.google.com/spreadsheets/d/$SHEET_DOC_ID/"

    @JvmStatic
    fun main(args: Array<String>) = runBlocking {
        println("Starting Retrosheet Sample App...")

        // Create Ktorfit instance with Retrosheet interceptor
        val ktorfit = Ktorfit.Builder()
            .baseUrl(BASE_URL)
            .httpClient {
                // Add logging for better debugging
                install(Logging) {
                    level = LogLevel.ALL
                }
            }
            .withRetrosheetInterceptor {
                // Enable logging
                setLogging(true)

                // Configure JSON serializer
                setJson(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })

                // Add the "config" sheet with its columns
                // The sheet has two columns: "key" (A) and "value" (B)
                addSheet("config", "key", "value")
            }
            .build()

        // Create service instance
//        val configService = ktorfit
val retrofit = ktorfit.create<ConfigService>()
//        try {
//            // Fetch configuration
//            val config = configService.getConfig()
//
//            // Display the configuration
//            println("Configuration loaded successfully:")
//            println("------------------------------")
//            println("Throughput Threshold: ${config.throughput_threshold}")
//            println("C Token: ${config.c_token}")
//            println("G Cookie: ${config.g_cookie}")
//            println("Latency Threshold: ${config.latency_threshold}")
//            println("Is Down: ${config.is_down}")
//            println("Down Reason: ${config.down_reason}")
//            println("Minimum Version: ${config.minimum_version}")
//            println("Latest Version Link: ${config.latest_version_link}")
//            println("Timeout Retry Count: ${config.timeout_retry_count}")
//            println("Jira Labels: ${config.jira_labels}")
//            println("Forced Match ID: ${config.forced_match_id}")
//            println("Forced Match Title: ${config.forced_match_title}")
//            println("Order By: ${config.order_by}")
//            println("------------------------------")
//        } catch (e: Exception) {
//            println("Error fetching configuration: ${e.message}")
//            e.printStackTrace()
//        }
    }
} 