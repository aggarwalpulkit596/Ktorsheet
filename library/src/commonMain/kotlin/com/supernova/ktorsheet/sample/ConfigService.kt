package com.supernova.ktorsheet.sample

import com.supernova.ktorsheet.annotations.KeyValue
import com.supernova.ktorsheet.sample.Config
import de.jensklingenberg.ktorfit.http.GET

/**
 * Service interface for fetching configuration data from Google Sheets
 */
interface ConfigService {
    /**
     * Fetches configuration as key-value pairs
     * The @KeyValue annotation tells Retrosheet to treat the response as key-value pairs
     */
    @KeyValue
    @GET("config")
    suspend fun getConfig(): Config
}

