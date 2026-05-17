# WeatherSnap - Android App

A production-quality Android weather app with live geocoding, weather data, CameraX photo capture,
image compression, and Room-persisted reports.

---

## Setup and Run

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 35
- JDK 17
- A physical Android device or emulator with API 26+

### Steps
1. Clone the repository:
   ```bash
   git clone <repo-url>
   cd WeatherSnap
   ```
2. Open the project in Android Studio.
3. Let Gradle sync and download all dependencies.
4. Select a device/emulator and click Run.

No API keys are required. The app uses the free Open-Meteo API (https://open-meteo.com/).

---

## Architecture Overview

```
WeatherSnap/
+-- data/
|   +-- api/          - Retrofit interfaces (GeocodingApi, WeatherApi), API DTOs
|   +-- db/           - Room: AppDatabase, ReportDao, ReportEntity
|   +-- model/        - Domain models: CityResult, WeatherData (Parcelable), WeatherReport
|   +-- repository/   - WeatherRepository, ReportRepository
+-- di/               - Hilt modules: NetworkModule, DatabaseModule, RepositoryModule
+-- ui/
|   +-- weather/      - WeatherScreen + WeatherViewModel
|   +-- createreport/ - CreateReportScreen + CreateReportViewModel
|   +-- camera/       - CameraScreen + CameraViewModel
|   +-- reports/      - SavedReportsScreen + SavedReportsViewModel
|   +-- components/   - Shared composables (WeatherInfoChip)
|   +-- theme/        - Color, Theme, Type
+-- navigation/       - Screen sealed class, WeatherSnapNavGraph
```

Pattern: MVVM + StateFlow + Hilt DI + Repository pattern
UI: Jetpack Compose + Material 3 (dark theme, #1A1A1A background, #C8E86A primary)
Navigation: Navigation Compose with animated slide and fade transitions
Async: Coroutines on Dispatchers.IO for network and DB; Dispatchers.Main for UI

---

## APIs Used

| API | Purpose | URL |
|-----|---------|-----|
| Open-Meteo Geocoding | City search by name | https://geocoding-api.open-meteo.com/v1/search |
| Open-Meteo Forecast | Current weather + hourly data | https://api.open-meteo.com/v1/forecast |

Why Open-Meteo?
- Completely free, no API key required
- Returns WMO weather codes, current weather, and hourly data in a single call
- High reliability and global coverage

Weather params used: current_weather=true, hourly=relativehumidity_2m,surface_pressure,windspeed_10m

---

## Developer Judgment Challenge - Draft Report Survival

### Problem
If the user selects a city, opens Create Report, captures a photo, enters notes, then rotates the
device or backgrounds the app (triggering process death) - the in-progress report must survive and
be fully recoverable without creating duplicate saved reports.

### Solution: SavedStateHandle-backed Draft State

CreateReportViewModel stores all draft state in SavedStateHandle:

```kotlin
private const val KEY_WEATHER = "draft_weather"
private const val KEY_IMAGE_PATH = "draft_image_path"
private const val KEY_ORIGINAL_SIZE = "draft_original_size"
private const val KEY_COMPRESSED_SIZE = "draft_compressed_size"
private const val KEY_NOTES = "draft_notes"
```

Why SavedStateHandle?
- Survives configuration changes (rotation) - ViewModel is re-used, state persisted in Bundle.
- Survives process death - SavedStateHandle is backed by the Activity's saved instance state,
  which Android serializes to disk before killing the process.

Key behaviors:

| Scenario | Behavior |
|----------|---------|
| Rotation | ViewModel re-used; initWithWeatherData() skips re-initialization if already set |
| Process death | State restored from SavedStateHandle in init block |
| Save success | clearDraft() called after successful DB insert - prevents duplicate saves |
| Back / Discard | Compressed image file deleted, SavedStateHandle cleared - no file leaks |

### Tradeoffs
- WeatherData must be Parcelable to be stored in SavedStateHandle (implemented with @Parcelize)
- Camera result is passed via shared rememberSaveable state in the NavGraph rather than
  SavedStateHandle on the camera back stack entry - this is simpler and sufficient since camera
  results are passed immediately on pop
- Notes and image path are saved incrementally on every change, so partial state is always current

---

## Known Limitations

1. Launcher icons - Uses default Android icon. Custom icon can be added to res/mipmap directories.
2. Offline fallback - Saved reports are always visible from Room (works offline). Weather fetch
   requires network; no cached weather data between sessions.
3. Hourly data sampling - Humidity and pressure use the first hourly entry (index 0, closest
   to midnight). A more precise approach would match the hourly entry to the current time.
4. Camera on emulator - CameraX may show a blank preview on some emulators. Test on a physical
   device for best results.
5. Navigation argument size - WeatherData is JSON-encoded in the navigation route. For very long
   city names this is fine; for production, a shared ViewModel or result API would be cleaner.

---

## Testing

```bash
# Unit tests
./gradlew test

# Instrumented tests
./gradlew connectedAndroidTest
```

Test coverage:
- WeatherRepositoryTest - All repository methods, WMO code mapping, failure cases
- WeatherViewModelTest - State transitions, caching, city selection, error handling (MockK + Turbine)
