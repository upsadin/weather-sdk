#  SimpleWeather SDK — Documentation Draft (v1)

## 📌 Overview

SimpleWeather SDK provides access to current weather information using the OpenWeather API.
It includes caching and two update strategies: on-demand and polling.

 The SDK ensures:

- ❌ Impossible to create two SDK instances with the same API key
- ✅ You can safely destroy an SDK instance and release resources
- ✅ Weather responses always follow a stable JSON schema

---

## 🚀 Quick Start
#### Installation
```xml
<dependency>
    <groupId>ru.pulitko</groupId>
    <artifactId>weather-sdk</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

#### Usage

```java
import ru.pulitko.weather.usecases.factory.WeatherSdkFactory;

/* Create SDK instance in On-Demand mode when you want to fetch or update weather data 
only when the client explicitly requests it.  
Ideal for applications where network usage should be minimized or real-time updates are not critical.*/
WeatherSdk sdk = WeatherSdkFactory.create(apiKey, Mode.ON_DEMAND);

/* Or create SDK instance in Polling mode when you want the SDK to proactively refresh weather data 
 for all cached cities at regular intervals.  
This ensures zero-latency responses for client requests and is suitable for applications 
where up-to-date weather data is important.*/
WeatherSdk sdk = WeatherSdkFactory.create(apiKey, Mode.POLLING);

// Fetch weather for a city (will update cache)
JsonNode berlinWeather = sdk.getWeather("Berlin");
System.out.println("Berlin weather: " + berlinWeather);
```

When finished, destroy SDK via factory to cleanup resources:
```java
WeatherSdkFactory.destroy(sdk);
```

## 🔧 Modes of Operation
Mode  | Description
------------- | -------------
ON_DEMAND | - If cache entry exists and valid → return immediately <br> - Then async refresh triggered in background <br> - If entry missing or expired → wait for API response → cache updated
POLLING  | Nothing updates on request. Everything updates in the background every N seconds (configurable)

Mode is set when creating SDK instance.

## 🧠 Caching Behavior
Rule  | Value
------------- | -------------
Cache implementation | Caffein
Max cities in cache | 10
Cache expiration time  | 10 minutes
LRU eviction | Yes (least recently used removed first)
Thread-safe  | ✅ (powered by Caffeine)




## ✅ API Contract
```java
JsonNode getWeather(String city)
```
Returns current weather for the city.
If cached and fresh → returns cached result.

## ✅ JSON Response Contract

The SDK always returns this JSON structure(guaranteed format):
```json
{
  "weather": {
    "main": "Clouds",
    "description": "scattered clouds"
  },
  "temperature": {
    "temp": 278.6,
    "feels_like": 275.5
  },
  "visibility": 10000,
  "wind": {
    "speed": 3.1
  },
  "datetime": 1680000000,
  "sys": {
    "sunrise": 1680001111,
    "sunset": 1680042111
  },
  "timezone": 3600,
  "name": "London"
}
```
OpenWeather raw JSON → mapped by response mapper inside SDK.


## 🛡 Error Handling
Exception  | Reason
------------- | -------------
InvalidArgumentException | null/empty city
InvalidApiKeyException | Missing or invalid key
ApiErrorException | API responded with error
CityNotFoundException | City not found
NetworkException  | Request failure
InvalidResponseException | JSON parsing failure
SdkException  | Unexpected internal issue

All methods fail fast and never return null.	

## 🔁 Retry Policy

Policy  | Setting
------------- | -------------
Attempts | 3 (customizable)
Retry only on | Network errors, 5xx responses

No retry on:
❌ invalid API key
❌ invalid city

## 🆗 Testing

The SDK is thoroughly tested with unit tests covering the following areas:

- **API Client (`HttpApiClient`)**  
  Tests ensure proper communication with the OpenWeather API, correct handling of network errors, retries, and response parsing.

- **Weather Cache (`WeatherCache`)**  
  Tests verify caching behavior, TTL expiration, and storage limits using Caffeine.

- **SDK Strategies (`OnDemandUpdateStrategy` and `PollingUpdateStrategy`)**
    - On-Demand: ensures cache updates happen when the client requests weather data.
    - Polling: verifies periodic updates for all cached cities and proper shutdown of internal executor.

- **SDK Factory (`WeatherSdkFactory`)**
    - Creation of SDK instances with different API keys.
    - Prevention of creating multiple instances with the same API key but different strategy.
    - Correct behavior of `destroy()` method including cleanup.

- **JSON Mapping (`WeatherJsonMapper`)**  
  Converts the raw OpenWeather JSON into the SDK-specific structure and handles invalid or null responses by throwing `InvalidResponseException`.

### Running Tests

To run all tests:

```java
mvn test
```
To build the project and run tests:
```java
mvn clean install
```
## 🧹 Lifecycle and Factory Rules
Create and destroy SDK instances only via SdkFactory:

Action  | Method
------------- | -------------
Create SDK instance | WeatherSdk sdk = WeatherSdkFactory.create(apiKey, mode)
Destroy SDK instance | WeatherSdkFactory.destroy(sdk)

Factory guarantees:

* one SDK instance per API key (attempting to create with an existing key will return the existing instance if
the mode matches);
* safe cleanup of background threads and HTTP resources on destroy;
* consistent instance registry to avoid accidental duplicates.

If you need a different mode for the same key, destroy the existing instance first, then create a new one.

## ✅ Requirements

* Java 11+ (uses JDK 11 HttpClient)

* Maven or Gradle build system

* Internet access for integration tests (or use WireMock for local testing)

Bundled/required libraries:

* Jackson (jackson-databind) — JSON parsing and manipulation

* Caffeine — in-memory cache

* SLF4J (API) — logging (bind any preferred logger implementation in your app)

* JUnit 5 + Mockito + WireMock (test scope)

## 📌 Implementation Notes / Best Practices

* API key handling: the key is stored in SDK instance only and never logged. Any debug logging that includes 
the key must mask it.

* Mapping: The SDK maps provider JSON → SDK JSON on every successful fetch. The cache stores the mapped JSON 
(so getWeather returns the already normalized JSON).

* Polling: Polling runs in a single-threaded ScheduledExecutorService per SDK instance (owned by SDK/strategy). 
destroy() stops the executor and waits for shutdown.

* Thread-safety: Caffeine provides thread-safe cache operations. The SDK coordinates minimal synchronization only 
where necessary. HTTP client (JDK HttpClient) is thread-safe.

* Extensibility: ApiClient is an interface — the factory currently creates a single HttpApiClient implementation, 
but switching to another provider or implementation requires only changing the factory, not SDK consumers.

## 🔧 Extensibility & Future Evolution

This SDK was designed with extensibility and clean architecture in mind:

✅ Strategy Pattern enables multiple weather update modes
→ You can easily introduce new update behaviors (e.g., hybrid, adaptive throttling, geolocation batch updates)

✅ Factory Pattern (WeatherSdkFactory) manages SDK lifecycle
→ It can be evolved into an Abstract Factory if multiple SDK implementations appear (e.g., different API providers)

✅ Loose coupling of components
→ API client, caching, JSON mapping, and update logic are fully replaceable or mockable

✅ Clear separation of responsibilities

  * Networking → WeatherApiClient
  * Caching → Caffeine embedded with flexible TTL
  * Data transformation → WeatherJsonMapper
  * Update orchestration → Strategy layer → Enables easier maintainability and onboarding of new developers

## 📌 Changelog
Version  | Notes
------------- | -------------
1.0.0 | Initial release — core SDK with caching, on-demand and polling strategies, mapper, retry logic, exceptions, and factory lifecycle management. 




