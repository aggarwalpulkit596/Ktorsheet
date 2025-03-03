# Retrosheet Sample App

This sample app demonstrates how to use the Retrosheet library to fetch data from a Google Sheet using Kotlin Multiplatform.

## Google Sheet Structure

The sample uses [this Google Sheet](https://docs.google.com/spreadsheets/d/1VLkdjYdRjITfy-2GLLqInBz4dWbQz7On0Dfm-bEvIiU/edit?usp=sharing) which contains configuration data in a key-value format:

| key                 | value                                |
|---------------------|--------------------------------------|
| throughput_threshold| 100.0                                |
| c_token             | 1234567890abcdef                     |
| g_cookie            | session=xyz123                       |
| latency_threshold   | 200.0                                |
| is_down             | false                                |
| down_reason         | Scheduled maintenance                |
| minimum_version     | 1.0.0                                |
| latest_version_link | https://example.com/download/latest  |
| timeout_retry_count | 3                                    |
| jira_labels         | bug,critical,frontend                |
| forced_match_id     | match_123                            |
| forced_match_title  | Championship Finals                  |
| order_by            | date_desc                            |

## How It Works

1. The app creates a Ktorfit instance with the Retrosheet interceptor
2. It configures the interceptor to use the "config" sheet with "key" and "value" columns
3. It creates a service interface with a method to fetch the configuration
4. It calls the service method and displays the configuration values

## Key Components

- `ConfigService.kt`: Interface defining the API for fetching configuration
- `SampleApp.kt`: Main application that demonstrates how to use Retrosheet
- `Config.kt`: Data class representing the configuration from the Google Sheet

## Running the Sample

To run the sample on JVM:

```bash
./gradlew :sample:runJvmApp
```

## Key Points to Note

1. **@KeyValue Annotation**: This tells Retrosheet to treat the response as key-value pairs
2. **Sheet Configuration**: We specify the sheet name and column names when setting up the interceptor
3. **Type Conversion**: Retrosheet automatically converts values to the appropriate types (String, Double, Int, Boolean)
4. **Error Handling**: The sample includes try-catch to handle potential errors

## Extending the Sample

You can extend this sample to:

1. Add more sheets with different data structures
2. Use the `@Read` annotation for custom SQL-like queries
3. Implement form submission with the `@Write` annotation
4. Add platform-specific UI to display the data 