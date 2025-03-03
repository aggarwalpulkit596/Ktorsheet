package com.supernova.ktorsheet

import com.supernova.ktorsheet.core.ColumnNameVerifier
import com.supernova.ktorsheet.core.GoogleFormHelper
import com.supernova.ktorsheet.data.ApiError
import com.supernova.ktorsheet.data.SheetError
import com.supernova.ktorsheet.sample.Config
import com.supernova.ktorsheet.utils.CsvConverter
import com.supernova.ktorsheet.utils.JsonValidator
import com.supernova.ktorsheet.utils.KeyValueUtils
import com.supernova.ktorsheet.utils.SheetUtils
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.converter.Converter
import de.jensklingenberg.ktorfit.converter.KtorfitResult
import de.jensklingenberg.ktorfit.converter.TypeData
import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.util.*
import io.ktor.utils.io.InternalAPI
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.serializer
import kotlin.reflect.KClass
import kotlin.reflect.KType

/**
 * Multiplatform implementation of RetrosheetInterceptor using Ktorfit
 */
class RetrosheetInterceptor private constructor(
    val isLoggingEnabled: Boolean = false,
    private val sheets: Map<String, Map<String, String>>,
    val forms: Map<String, String>,
    internal val json: Json
) {
    companion object {
        private const val TAG = "RetrosheetInterceptor"
        private const val URL_START = "https://docs.google.com/spreadsheets/d"
        private const val ERROR_NO_COLUMN_START = "Invalid query: NO_COLUMN"
        const val ERROR_UNKNOWN = "Something went wrong"

        private val URL_REGEX by lazy {
            "https://docs\\.google\\.com/spreadsheets/d/(?<docId>.+)/(?<params>.+)".toRegex()
        }

        // Simplified type check for multiplatform
        private fun isReturnTypeList(returnType: KType): Boolean {
            val typeName = returnType.toString()
            return typeName.contains("List") || typeName.contains("Collection") ||
                    typeName.contains("Array")
        }
    }

    class Builder {
        private val sheets = mutableMapOf<String, Map<String, String>>()
        private val forms = mutableMapOf<String, String>()
        private var isLoggingEnabled: Boolean = false
        private var json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun build(): RetrosheetInterceptor {
            return RetrosheetInterceptor(
                isLoggingEnabled,
                sheets,
                forms,
                json
            )
        }

        fun setLogging(isLoggingEnabled: Boolean): Builder {
            this.isLoggingEnabled = isLoggingEnabled
            return this
        }

        fun setJson(json: Json): Builder {
            this.json = json
            return this
        }

        fun addSheet(sheetName: String, columnMap: Map<String, String>): Builder {
            ColumnNameVerifier(columnMap.keys).verify()
            this.sheets[sheetName] = columnMap
            return this
        }

        /**
         * Columns should be in order
         */
        fun addSheet(sheetName: String, vararg columns: String): Builder {
            return addSheet(
                sheetName,
                SheetUtils.toLetterMap(*columns)
            )
        }

        fun addForm(endPoint: String, formLink: String): Builder {
            if (endPoint.contains('/')) {
                throw IllegalArgumentException("Form endPoint name cannot contains '/'. Found '$endPoint'")
            }
            forms[endPoint] = formLink
            return this
        }
    }

    // Custom Ktorfit converter for handling Retrosheet responses
    class RetrosheetConverter(private val json: Json) : Converter.Factory {
        override fun suspendResponseConverter(
            typeData: TypeData,
            ktorfit: Ktorfit
        ): Converter.SuspendResponseConverter<HttpResponse, *> {
            return object : Converter.SuspendResponseConverter<HttpResponse, Any> {
                override suspend fun convert(result: KtorfitResult): Any {
                    return when (result) {
                        is KtorfitResult.Failure -> {
                            return result
                        }

                        is KtorfitResult.Success -> {
                            val retrosheetResponse = result.response.request.attributes.getOrNull(
                                AttributeKey<String>("retrosheet_response")
                            )

                            // Get serializer for the target type from typeData
                            val serializer =
                                createKeyValueArraySerializerFromType<Config>(typeData.typeInfo.kotlinType!!)

                            // Map each key-value pair to the class object
                            return json.decodeFromString(serializer, retrosheetResponse!!)
                        }
                    }
                }
            }
        }
    }

    // Ktorfit plugin implementation
    class KtorfitPlugin(val interceptor: RetrosheetInterceptor) :
        HttpClientPlugin<KtorfitPlugin.Config, KtorfitPlugin> {

        class Config {
            // Configuration options if needed
        }

        override val key = AttributeKey<KtorfitPlugin>("RetrosheetInterceptor")

        override fun prepare(block: Config.() -> Unit): KtorfitPlugin {
            return KtorfitPlugin(interceptor)
        }

        override fun install(plugin: KtorfitPlugin, scope: HttpClient) {
            // Implement client hooks for processing requests and responses
            scope.plugin(HttpSend).intercept { request ->
                // Process outgoing request
                val originalUrl = request.url.toString()

                when {
                    GoogleFormHelper.isGoogleFormSubmit(originalUrl) -> {
                        // Extract form endpoint from URL
                        val url = request.url.toString()
                        val endpointRegex = ".+/([^/]+)$".toRegex()
                        val endpoint = endpointRegex.find(url)?.groupValues?.getOrNull(1)

                        // Find corresponding form URL
                        val formUrl = interceptor.forms[endpoint]

                        // Create a new request targeting the Google Form
                        val formRequest = HttpRequestBuilder().apply {
                            url(formUrl)
                            method = HttpMethod.Post

                            // Transfer form data from original request
//                            if (request.bodyType is FormDataContent) {
                            setBody(request.body)
//                            }
                        }

                        // Execute form submission
                        execute(formRequest)
                    }

                    isRetrosheetUrl(originalUrl) -> {
                        // Handle Retrosheet URL
                        val (sheetName, modifiedRequest) = getModifiedRequest(request)
                        val response = execute(modifiedRequest)

                        // Process response body
                        val responseBody = response.response.bodyAsText()

                        // Check if it's a JSON error response
                        val isSpreadsheetError =
                            JsonValidator.isValidJsonObject(responseBody, interceptor.json)

                        if (isSpreadsheetError) {
                            // Process sheet error
                            val sheetError =
                                interceptor.json.decodeFromString<SheetError>(responseBody).apply {
                                    this.sheetName = sheetName
                                    for (error in errors) {
                                        error.humanMessage =
                                            translateErrorMessage(sheetName, error.detailedMessage)
                                    }
                                }

                            // Create API error response
                            val apiError = ApiError(
                                HttpStatusCode.BadRequest.value,
                                sheetError.errors.firstOrNull()?.humanMessage ?: ERROR_UNKNOWN,
                                sheetError
                            )

                            val jsonResponse = interceptor.json.encodeToString(apiError)

                            // Store the processed response in the request attributes
                            request.attributes.put(
                                AttributeKey("retrosheet_response"),
                                jsonResponse
                            )

                            // Execute the original request but our converter will handle the response
                            execute(request)
                        } else {
                            // Process CSV response
                            // Determine if it's a KeyValue response
                            val isKeyValue = isKeyValueRequest(request)

                            val processedBody = if (isKeyValue) {
                                KeyValueUtils.transform(responseBody)
                            } else {
                                responseBody
                            }

                            // Convert CSV to JSON
                            val isListType =
                                request.attributes.getOrNull(AttributeKey<Boolean>("is_return_type_list"))
                                    ?: false

                            val csvJson = CsvConverter.convertCsvToJson(
                                processedBody,
                                true,
                                interceptor.json
                            )

                            if (csvJson != null) {
                                if (interceptor.isLoggingEnabled) {
                                    println("$TAG : GET <--- $csvJson")
                                }

                                // Store the processed response in the request attributes
                                request.attributes.put(
                                    AttributeKey("retrosheet_response"),
                                    csvJson
                                )

                                // Execute the original request but our converter will handle the response
                                execute(request)
                            } else {
                                // No data found
                                val errorJson = interceptor.json.encodeToString(
                                    ApiError(
                                        HttpStatusCode.NotFound.value,
                                        "No data found",
                                        null
                                    )
                                )

                                // Store the processed response in the request attributes
                                request.attributes.put(
                                    AttributeKey("retrosheet_response"),
                                    errorJson
                                )

                                // Execute the original request but our converter will handle the response
                                execute(request)
                            }
                        }
                    }

                    else -> {
                        // Pass through for non-Retrosheet URLs
                        execute(request)
                    }
                }
            }
        }

        private fun isRetrosheetUrl(url: String): Boolean {
            return url.startsWith(URL_START)
        }

        private fun isKeyValueRequest(request: HttpRequestBuilder): Boolean {
            // Check for KeyValue annotation
            val keyValueAttr = AttributeKey<Boolean>("keyvalue")
            return request.attributes.getOrNull(keyValueAttr) == true
        }

        @OptIn(InternalAPI::class)
        private fun getModifiedRequest(request: HttpRequestBuilder): Pair<String, HttpRequestBuilder> {
            val url = request.url.toString()
            val matcher = URL_REGEX.find(url)
                ?: throw IllegalArgumentException("URL '$url' doesn't match with expected RegEx")

            // Getting docId from URL
            val docId = matcher.groups[1]?.value
                ?: throw IllegalArgumentException("Couldn't find docId from URL '$url'")

            // Getting page name from URL
            val params = matcher.groups[2]?.value
                ?: throw IllegalArgumentException("Couldn't find params from URL '$url'. You must specify the page name")

            val sheetName = parseSheetName(params)

            // If this is a KeyValue request, set the is_return_type_list attribute to true
            if (isKeyValueRequest(request)) {
                request.attributes.put(AttributeKey("is_return_type_list"), true)
            }

            // Creating real URL
            val realUrl = buildSheetUrl(
                request,
                docId,
                sheetName,
                params,
                interceptor.sheets[sheetName]
                    ?: error("Couldn't find sheet column map for sheet name '$sheetName'")
            )

            if (interceptor.isLoggingEnabled) {
                val sanitizedUrl = realUrl.replace(" ", "%20")
                println("$TAG : GET --> $sanitizedUrl")
                println(
                    "$TAG : GET (html) --> ${
                        sanitizedUrl.replace(
                            "tqx=out:csv",
                            "tqx=out:html"
                        )
                    }"
                )
            }

            // Create modified request with new URL
            val modifiedRequest = HttpRequestBuilder().apply {
                url(realUrl)
                method = request.method
                headers.appendAll(request.headers)
                body = request.body
            }

            return Pair(sheetName, modifiedRequest)
        }

        private fun parseSheetName(params: String): String {
            return params.split("?")[0]
        }

        private fun buildSheetUrl(
            request: HttpRequestBuilder,
            docId: String,
            sheetName: String,
            params: String,
            columnMap: Map<String, String>
        ): String {
            // Parse query parameters
            val queryParams = parseQueryParams(params)

            // Build the base URL
            val baseUrl = "https://docs.google.com/spreadsheets/d/$docId/gviz/tq"

            // Add required parameters
            val urlBuilder = URLBuilder(baseUrl).apply {
                parameters.append("tqx", "out:csv")
                parameters.append("sheet", sheetName)

                // Add query if present
                val query = buildQuery(request, queryParams, columnMap)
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

        private fun buildQuery(
            request: HttpRequestBuilder,
            params: Map<String, String>,
            columnMap: Map<String, String>
        ): String {
            // Check for Read annotation
            val readAnnotation = request.attributes.getOrNull(AttributeKey<String>("read"))

            if (readAnnotation != null) {
                // Use the SQL query from the Read annotation
                return transformQuery(readAnnotation, columnMap)
            }

            // Support for various query components from URL parameters
            val whereClause = params["where"]?.let { "where $it" } ?: ""
            val selectClause = params["select"]?.let { "select $it" } ?: "select *"
            val orderByClause = params["orderBy"]?.let { "order by $it" } ?: ""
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

        private fun transformQuery(query: String, columnMap: Map<String, String>): String {
            var transformedQuery = query

            // Replace column names with their corresponding letters
            for ((columnName, letter) in columnMap) {
                transformedQuery = transformedQuery.replace(columnName, letter, ignoreCase = true)
            }

            return transformedQuery
        }

        private fun translateErrorMessage(
            sheetName: String,
            detailedMessage: String
        ): String {
            var humanMessage = detailedMessage
            if (humanMessage.startsWith(ERROR_NO_COLUMN_START)) {
                // It's a wrong column problem. Now find the column name
                val errorPart = humanMessage.substring(ERROR_NO_COLUMN_START.length)
                var modErrorPart = errorPart
                interceptor.sheets[sheetName]?.let { table ->
                    for (entry in table) {
                        if (modErrorPart.contains(entry.value, ignoreCase = true)) {
                            modErrorPart = modErrorPart.replace(entry.value, entry.key)
                            break
                        }
                    }
                }

                humanMessage = ERROR_NO_COLUMN_START + modErrorPart
            }
            return humanMessage
        }
    }
}

/**
 * Extension function to install the RetrosheetInterceptor plugin on a Ktorfit.Builder
 */
fun Ktorfit.Builder.withRetrosheetInterceptor(block: RetrosheetInterceptor.Builder.() -> Unit): Ktorfit.Builder {
    val interceptor = RetrosheetInterceptor.Builder().apply(block).build()
    // Add the custom converter
    converterFactories(RetrosheetInterceptor.RetrosheetConverter(interceptor.json))
    // Install the plugin
    httpClient {
        install(RetrosheetInterceptor.KtorfitPlugin(interceptor))
    }

    return this
}

@Serializable
private data class KeyValuePair(val key: String, val value: JsonElement)

@OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
fun <T : Any> createKeyValueArraySerializer(kClass: KClass<T>): KSerializer<T> {
    // Get the serializer for the target class
    val targetSerializer = kClass.serializer()

    return object : KSerializer<T> {
        // Define the surrogate data class for key-value pairs

        // Delegate serializer for the list
        private val delegateSerializer = ListSerializer(KeyValuePair.serializer())

        override val descriptor: SerialDescriptor = SerialDescriptor(
            "KeyValueArray<${kClass.simpleName}>",
            delegateSerializer.descriptor
        )

        override fun deserialize(decoder: Decoder): T {
            // Convert the list of key-value pairs to a JSON object
            val keyValueList = delegateSerializer.deserialize(decoder)

            val jsonObject = buildJsonObject {
                keyValueList.forEach { (key, value) ->
                    put(key, value)
                }
            }

            // Decode the JSON object into the target class
            return Json { ignoreUnknownKeys = true }.decodeFromJsonElement(
                targetSerializer,
                jsonObject
            )
        }

        override fun serialize(encoder: Encoder, value: T) {
            throw NotImplementedError("Serialization to key-value array not implemented")
        }
    }
}

// Create a serializer for KType if needed
@OptIn(ExperimentalSerializationApi::class)
fun <T : Any> createKeyValueArraySerializerFromType(type: KType): KSerializer<T> {
    @Suppress("UNCHECKED_CAST")
    return createKeyValueArraySerializer(type.classifier as KClass<T>)
}